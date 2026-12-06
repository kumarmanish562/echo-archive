package com.echoarchive.community.api;

import com.echoarchive.community.api.dto.ContributionAndAnnotationDtos.CreateContributionRequest;
import com.echoarchive.community.api.dto.ContributionAndAnnotationDtos.UpdateContributionRequest;
import com.echoarchive.community.domain.model.ContributionHistoryEntry;
import com.echoarchive.community.domain.model.ContributionStatus;
import com.echoarchive.community.domain.model.KnowledgeContribution;
import com.echoarchive.community.domain.port.CommunityAuthorizationPort;
import com.echoarchive.community.domain.service.ContributionAndReviewService;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/community/contributions")
public class ContributionController {

    private final ContributionAndReviewService service;
    private final CommunityAuthorizationPort authorizationPort;

    public ContributionController(ContributionAndReviewService service, CommunityAuthorizationPort authorizationPort) {
        this.service = service;
        this.authorizationPort = authorizationPort;
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<KnowledgeContribution> createContribution(
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyHeader,
        @Valid @RequestBody CreateContributionRequest req
    ) {
        String idemKey = req.idempotencyKey() != null ? req.idempotencyKey() : idempotencyHeader;
        return ResponseEntity.ok(service.createContribution(
            userId, authorizationPort.isPlatformAdmin(authentication),
            req.archiveRecordId(), req.contributionType(), req.title(),
            req.proposedContent(), req.supportingReferences(), req.submitImmediately(), idemKey
        ));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<KnowledgeContribution>> listContributions(
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestParam(required = false) UUID organizationId,
        @RequestParam(required = false) ContributionStatus status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(service.listContributions(
            userId, authorizationPort.isPlatformAdmin(authentication), organizationId, status, page, size
        ));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<KnowledgeContribution> getContribution(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication
    ) {
        return ResponseEntity.ok(service.getContribution(
            id, userId, authorizationPort.isPlatformAdmin(authentication)
        ));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<KnowledgeContribution> updateDraft(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        @Valid @RequestBody UpdateContributionRequest req
    ) {
        return ResponseEntity.ok(service.updateDraft(id, userId, req.title(), req.proposedContent(), req.supportingReferences()));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<KnowledgeContribution> submit(@PathVariable UUID id, @CurrentUser UUID userId) {
        return ResponseEntity.ok(service.submit(id, userId));
    }

    @PostMapping("/{id}/withdraw")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<KnowledgeContribution> withdraw(@PathVariable UUID id, @CurrentUser UUID userId) {
        return ResponseEntity.ok(service.withdraw(id, userId));
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<ContributionHistoryEntry>> history(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication
    ) {
        return ResponseEntity.ok(service.listHistory(id, userId, authorizationPort.isPlatformAdmin(authentication)));
    }
}
