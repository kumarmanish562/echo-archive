package com.echoarchive.discoveryintelligence.api;

import com.echoarchive.discoveryintelligence.api.dto.DiscoveryIntelligenceDtos.CreateResearchPathwayRequest;
import com.echoarchive.discoveryintelligence.application.pathway.ResearchPathwayService;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.ResearchPathway;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.ResearchPathwaySummary;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceAuthorizationPort;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/discovery-intelligence/pathways")
public class ResearchPathwayController {

    private final ResearchPathwayService pathwayService;
    private final DiscoveryIntelligenceAuthorizationPort authorizationPort;

    public ResearchPathwayController(
        ResearchPathwayService pathwayService,
        DiscoveryIntelligenceAuthorizationPort authorizationPort
    ) {
        this.pathwayService = pathwayService;
        this.authorizationPort = authorizationPort;
    }

    @GetMapping
    public ResponseEntity<List<ResearchPathwaySummary>> listPathways(
        @CurrentUser UUID userId,
        Authentication auth,
        @RequestParam(defaultValue = "20") int limit
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(pathwayService.listVisiblePathways(userId, admin, limit));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResearchPathway> getPathway(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID id
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(pathwayService.getAuthorizedPathway(userId, admin, id));
    }

    @PostMapping
    public ResponseEntity<ResearchPathway> createPathway(
        @CurrentUser UUID userId,
        Authentication auth,
        @Valid @RequestBody CreateResearchPathwayRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        ResearchPathway created = pathwayService.createPathway(
            userId, admin, req.title(), req.description(), req.rootRecordId(),
            req.visibility(), req.filters(), req.nodes(), req.edges()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePathway(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID id
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        pathwayService.deletePathway(userId, admin, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/{id}/export", produces = MediaType.TEXT_MARKDOWN_VALUE)
    public ResponseEntity<String> exportSummary(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID id
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        String markdown = pathwayService.exportSummaryMarkdown(userId, admin, id);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"research-pathway-" + id + ".md\"")
            .body(markdown);
    }
}
