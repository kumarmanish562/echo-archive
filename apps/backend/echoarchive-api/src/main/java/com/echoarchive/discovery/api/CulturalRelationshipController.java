package com.echoarchive.discovery.api;

import com.echoarchive.discovery.api.dto.DiscoveryDtos.ProposeRelationshipRequest;
import com.echoarchive.discovery.api.dto.DiscoveryDtos.ReviewRelationshipRequest;
import com.echoarchive.discovery.domain.model.TimelineAndRelationshipModels.CulturalRelationship;
import com.echoarchive.discovery.domain.port.DiscoveryAuthorizationPort;
import com.echoarchive.discovery.domain.service.CulturalRelationshipService;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/discovery")
public class CulturalRelationshipController {

    private final CulturalRelationshipService relationshipService;
    private final DiscoveryAuthorizationPort authorizationPort;

    public CulturalRelationshipController(
        CulturalRelationshipService relationshipService,
        DiscoveryAuthorizationPort authorizationPort
    ) {
        this.relationshipService = relationshipService;
        this.authorizationPort = authorizationPort;
    }

    @GetMapping("/records/{recordId}/relationships")
    public ResponseEntity<List<CulturalRelationship>> getRecordRelationships(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID recordId
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(relationshipService.getRecordRelationships(userId, admin, recordId));
    }

    @GetMapping("/relationships/{id}")
    public ResponseEntity<CulturalRelationship> getRelationship(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID id
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(relationshipService.getRelationship(userId, admin, id));
    }

    @PostMapping("/relationships")
    public ResponseEntity<CulturalRelationship> proposeRelationship(
        @CurrentUser UUID userId,
        Authentication auth,
        @Valid @RequestBody ProposeRelationshipRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        CulturalRelationship created = relationshipService.proposeRelationship(
            userId, admin, req.sourceRecordId(), req.targetRecordId(),
            req.relationshipType(), req.description(), req.supportingReferences()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/relationships/{id}/review")
    public ResponseEntity<CulturalRelationship> reviewRelationship(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID id,
        @Valid @RequestBody ReviewRelationshipRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(relationshipService.reviewRelationship(
            userId, admin, id, req.decision(), req.reviewNotes()
        ));
    }
}
