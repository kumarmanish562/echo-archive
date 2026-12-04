package com.echoarchive.search.api;

import com.echoarchive.search.api.dto.ReindexRequest;
import com.echoarchive.search.api.dto.SearchSourcePolicyRequest;
import com.echoarchive.search.domain.model.IndexVersion;
import com.echoarchive.search.domain.model.IndexingJob;
import com.echoarchive.search.domain.model.SearchSourcePolicy;
import com.echoarchive.search.domain.repository.IndexingJobRepository;
import com.echoarchive.search.domain.repository.SearchIndexRepository;
import com.echoarchive.search.domain.repository.SearchSourcePolicyRepository;
import com.echoarchive.search.domain.service.IndexingJobOrchestrator;
import com.echoarchive.search.domain.service.SearchAuthorizationService;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/search/admin")
public class SearchAdminController {

    private final IndexingJobOrchestrator orchestrator;
    private final IndexingJobRepository jobRepository;
    private final SearchIndexRepository indexRepository;
    private final SearchSourcePolicyRepository policyRepository;
    private final SearchAuthorizationService authorizationService;

    public SearchAdminController(
        IndexingJobOrchestrator orchestrator,
        IndexingJobRepository jobRepository,
        SearchIndexRepository indexRepository,
        SearchSourcePolicyRepository policyRepository,
        SearchAuthorizationService authorizationService
    ) {
        this.orchestrator = orchestrator;
        this.jobRepository = jobRepository;
        this.indexRepository = indexRepository;
        this.policyRepository = policyRepository;
        this.authorizationService = authorizationService;
    }

    @PostMapping("/reindex")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<IndexingJob> triggerReindex(
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestBody ReindexRequest request
    ) {
        boolean platformAdmin = authorizationService.isPlatformAdmin(authentication);
        authorizationService.assertCanAdministerSearch(userId, request.organizationId(), platformAdmin);

        if (request.sourceType() != null && request.sourceId() != null) {
            IndexingJob job = orchestrator.triggerIncrementalSourceReindex(
                request.sourceType(),
                request.sourceId(),
                request.organizationId(),
                request.idempotencyKey(),
                userId
            );
            return ResponseEntity.ok(job);
        }

        IndexingJob job = orchestrator.triggerFullReindex(
            request.organizationId(),
            request.providerId(),
            request.autoActivate() == null || request.autoActivate(),
            Boolean.TRUE.equals(request.forceReembed()),
            request.idempotencyKey(),
            userId
        );
        return ResponseEntity.ok(job);
    }

    @GetMapping("/jobs")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<IndexingJob>> listJobs(
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestParam(required = false) UUID organizationId,
        @RequestParam(defaultValue = "25") int limit
    ) {
        boolean platformAdmin = authorizationService.isPlatformAdmin(authentication);
        authorizationService.assertCanAdministerSearch(userId, organizationId, platformAdmin);
        return ResponseEntity.ok(jobRepository.findRecentJobs(limit));
    }

    @GetMapping("/jobs/{jobId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<IndexingJob> getJob(
        @PathVariable UUID jobId,
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestParam(required = false) UUID organizationId
    ) {
        boolean platformAdmin = authorizationService.isPlatformAdmin(authentication);
        authorizationService.assertCanAdministerSearch(userId, organizationId, platformAdmin);
        return jobRepository.findById(jobId)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/index-versions")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<IndexVersion>> listIndexVersions(
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestParam(required = false) UUID organizationId
    ) {
        boolean platformAdmin = authorizationService.isPlatformAdmin(authentication);
        authorizationService.assertCanAdministerSearch(userId, organizationId, platformAdmin);
        return ResponseEntity.ok(indexRepository.findAllIndexVersions());
    }

    @PostMapping("/index-versions/{versionId}/activate")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<IndexVersion> activateVersion(
        @PathVariable UUID versionId,
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestParam(required = false) UUID organizationId
    ) {
        boolean platformAdmin = authorizationService.isPlatformAdmin(authentication);
        authorizationService.assertCanAdministerSearch(userId, organizationId, platformAdmin);
        return ResponseEntity.ok(orchestrator.activateValidatedVersion(versionId));
    }

    @PutMapping("/policies")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<SearchSourcePolicy> upsertPolicy(
        @CurrentUser UUID userId,
        Authentication authentication,
        @Valid @RequestBody SearchSourcePolicyRequest request
    ) {
        boolean platformAdmin = authorizationService.isPlatformAdmin(authentication);
        authorizationService.assertCanAdministerSearch(userId, request.organizationId(), platformAdmin);
        SearchSourcePolicy saved = policyRepository.saveOrUpdate(new SearchSourcePolicy(
            null,
            request.sourceType(),
            request.sourceId(),
            request.organizationId(),
            request.archiveRecordId(),
            request.collectionId(),
            request.aiIndexingAllowed(),
            request.publicSearchAllowed(),
            request.culturalSensitivity(),
            request.restrictionReason(),
            userId,
            Instant.now(),
            Instant.now()
        ));
        return ResponseEntity.ok(saved);
    }

    @GetMapping("/policies")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<SearchSourcePolicy>> listPolicies(
        @RequestParam UUID organizationId,
        @CurrentUser UUID userId,
        Authentication authentication
    ) {
        boolean platformAdmin = authorizationService.isPlatformAdmin(authentication);
        authorizationService.assertCanAdministerSearch(userId, organizationId, platformAdmin);
        return ResponseEntity.ok(policyRepository.findByOrganization(organizationId));
    }
}
