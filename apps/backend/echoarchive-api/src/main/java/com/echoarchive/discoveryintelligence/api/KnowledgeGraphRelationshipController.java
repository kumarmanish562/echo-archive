package com.echoarchive.discoveryintelligence.api;

import com.echoarchive.discoveryintelligence.api.dto.DiscoveryIntelligenceDtos.ProposeKnowledgeRelationshipRequest;
import com.echoarchive.discoveryintelligence.api.dto.DiscoveryIntelligenceDtos.ReviewKnowledgeRelationshipRequest;
import com.echoarchive.discoveryintelligence.application.graph.KnowledgeGraphTraversalService;
import com.echoarchive.discoveryintelligence.application.graph.RelationshipGovernanceService;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.RelationshipStatus;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceAuthorizationPort;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/discovery-intelligence")
public class KnowledgeGraphRelationshipController {

    private final KnowledgeGraphTraversalService traversalService;
    private final RelationshipGovernanceService relationshipService;
    private final DiscoveryIntelligenceAuthorizationPort authorizationPort;

    public KnowledgeGraphRelationshipController(
        KnowledgeGraphTraversalService traversalService,
        RelationshipGovernanceService relationshipService,
        DiscoveryIntelligenceAuthorizationPort authorizationPort
    ) {
        this.traversalService = traversalService;
        this.relationshipService = relationshipService;
        this.authorizationPort = authorizationPort;
    }

    @GetMapping("/graph/{recordId}")
    public ResponseEntity<RelationshipGraph> exploreGraph(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID recordId,
        @RequestParam(defaultValue = "2") int depth,
        @RequestParam(required = false) String region,
        @RequestParam(required = false) String language,
        @RequestParam(required = false) UUID historicalPeriodId
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(traversalService.exploreGraph(
            userId, admin, recordId, depth, region, language, historicalPeriodId
        ));
    }

    @GetMapping("/relationships")
    public ResponseEntity<List<KnowledgeRelationship>> listByStatus(
        @CurrentUser UUID userId,
        Authentication auth,
        @RequestParam(defaultValue = "PROPOSED") RelationshipStatus status,
        @RequestParam(defaultValue = "30") int limit
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(relationshipService.listByStatus(userId, admin, status, limit));
    }

    @PostMapping("/relationships")
    public ResponseEntity<KnowledgeRelationship> proposeRelationship(
        @CurrentUser UUID userId,
        Authentication auth,
        @Valid @RequestBody ProposeKnowledgeRelationshipRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        KnowledgeRelationship created = relationshipService.proposeRelationship(
            userId, admin, req.sourceRecordId(), req.targetRecordId(),
            req.relationshipType(), req.description(), req.proposalOrigin(),
            req.confidence(), req.evidenceAssessment(), req.evidenceItems()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/relationships/{id}/review")
    public ResponseEntity<KnowledgeRelationship> reviewRelationship(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID id,
        @Valid @RequestBody ReviewKnowledgeRelationshipRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(relationshipService.reviewRelationship(
            userId, admin, id, req.decision(), req.reviewNotes()
        ));
    }

    @GetMapping("/relationships/{id}/history")
    public ResponseEntity<List<RelationshipReviewEntry>> getReviewHistory(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID id
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(relationshipService.getReviewHistory(userId, admin, id));
    }
}
