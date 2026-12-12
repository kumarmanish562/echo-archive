package com.echoarchive.governance.api;

import com.echoarchive.governance.application.CulturalGovernanceService;
import com.echoarchive.governance.application.DataLifecycleService;
import com.echoarchive.governance.application.WorkerReliabilityAndBackupService;
import com.echoarchive.governance.domain.model.GovernanceModels.*;
import com.echoarchive.governance.domain.port.ResourceAuthorizationService;
import com.echoarchive.interoperability.domain.port.InteroperabilityAuthorizationPort;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/governance")
public class GovernanceController {

    private final CulturalGovernanceService culturalGovernanceService;
    private final DataLifecycleService dataLifecycleService;
    private final WorkerReliabilityAndBackupService reliabilityService;
    private final ResourceAuthorizationService resourceAuth;
    private final InteroperabilityAuthorizationPort authorizationPort;

    public GovernanceController(
        CulturalGovernanceService culturalGovernanceService,
        DataLifecycleService dataLifecycleService,
        WorkerReliabilityAndBackupService reliabilityService,
        ResourceAuthorizationService resourceAuth,
        InteroperabilityAuthorizationPort authorizationPort
    ) {
        this.culturalGovernanceService = culturalGovernanceService;
        this.dataLifecycleService = dataLifecycleService;
        this.reliabilityService = reliabilityService;
        this.resourceAuth = resourceAuth;
        this.authorizationPort = authorizationPort;
    }

    @PutMapping("/rights")
    public ResponseEntity<CulturalRightsPolicy> upsertRightsPolicy(
        @CurrentUser UUID userId, Authentication auth, @Valid @RequestBody UpsertRightsRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        CulturalRightsPolicy input = new CulturalRightsPolicy(
            req.archiveRecordId(), req.organizationId(), req.recordVisibility(),
            req.mediaViewAllowed(), req.mediaDownloadAllowed(), req.mediaReproduceAllowed(),
            req.translateAllowed(), req.aiIndexAllowed(), req.aiProcessAllowed(),
            req.preciseLocationAllowed(), req.exportAllowed(), req.commercialUseAllowed(),
            1, userId, Instant.now()
        );
        return ResponseEntity.ok(culturalGovernanceService.upsertRightsPolicy(userId, admin, input));
    }

    @GetMapping("/rights/{recordId}")
    public ResponseEntity<CulturalRightsPolicy> getRightsPolicy(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID recordId
    ) {
        return ResponseEntity.ok(culturalGovernanceService.getRightsPolicy(
            userId, authorizationPort.isPlatformAdmin(auth), recordId
        ));
    }

    @GetMapping("/rights/{recordId}/check/{right}")
    public ResponseEntity<Map<String, Object>> checkRight(
        @CurrentUser UUID userId, Authentication auth,
        @PathVariable UUID recordId, @PathVariable CulturalRight right
    ) {
        boolean allowed = resourceAuth.hasRightForRecord(
            userId, authorizationPort.isPlatformAdmin(auth), recordId, right
        );
        return ResponseEntity.ok(Map.of("archiveRecordId", recordId, "right", right.name(), "allowed", allowed));
    }

    @PostMapping("/consents")
    public ResponseEntity<ConsentRecord> recordConsent(
        @CurrentUser UUID userId, Authentication auth, @Valid @RequestBody CreateConsentRequest req
    ) {
        ConsentRecord input = new ConsentRecord(
            null, req.organizationId(), req.archiveRecordId(), req.mediaAssetId(),
            req.subjectName(), req.representativeName(), req.purpose(), req.scope(),
            req.authorizedUsages(), req.evidenceReference(), req.consentDate(), req.expiresAt(),
            null, null, ConsentStatus.ACTIVE, userId, Instant.now()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(culturalGovernanceService.recordConsent(userId, authorizationPort.isPlatformAdmin(auth), input));
    }

    @GetMapping("/consents")
    public ResponseEntity<List<ConsentRecord>> listConsents(
        @CurrentUser UUID userId, Authentication auth, @RequestParam UUID organizationId
    ) {
        return ResponseEntity.ok(culturalGovernanceService.listConsents(
            userId, authorizationPort.isPlatformAdmin(auth), organizationId
        ));
    }

    @PostMapping("/consents/{id}/revoke")
    public ResponseEntity<ConsentRecord> revokeConsent(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID id,
        @RequestBody(required = false) RevokeConsentRequest req
    ) {
        return ResponseEntity.ok(culturalGovernanceService.revokeConsent(
            userId, authorizationPort.isPlatformAdmin(auth), id, req != null ? req.reason() : "Consent revoked"
        ));
    }

    @PostMapping("/restrictions")
    public ResponseEntity<CulturalRestrictionRequest> submitRestriction(
        @CurrentUser UUID userId, Authentication auth, @Valid @RequestBody SubmitRestrictionRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(culturalGovernanceService.submitRestrictionRequest(
            userId, authorizationPort.isPlatformAdmin(auth), req.organizationId(),
            req.archiveRecordId(), req.concernSummary(), req.requestedRestrictionLevel()
        ));
    }

    @GetMapping("/restrictions")
    public ResponseEntity<List<CulturalRestrictionRequest>> listRestrictions(
        @CurrentUser UUID userId, Authentication auth, @RequestParam UUID organizationId
    ) {
        return ResponseEntity.ok(culturalGovernanceService.listRestrictionRequests(
            userId, authorizationPort.isPlatformAdmin(auth), organizationId
        ));
    }

    @PostMapping("/restrictions/{id}/review")
    public ResponseEntity<CulturalRestrictionRequest> reviewRestriction(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID id,
        @Valid @RequestBody ReviewRestrictionRequest req
    ) {
        return ResponseEntity.ok(culturalGovernanceService.reviewRestrictionRequest(
            userId, authorizationPort.isPlatformAdmin(auth), id, req.approve(), req.rationale()
        ));
    }

    @PostMapping("/privacy/exports")
    public ResponseEntity<UserDataExport> exportMyData(@CurrentUser UUID userId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(dataLifecycleService.exportPersonalData(userId));
    }

    @GetMapping("/privacy/exports")
    public ResponseEntity<List<UserDataExport>> listMyExports(@CurrentUser UUID userId) {
        return ResponseEntity.ok(dataLifecycleService.listMyExports(userId));
    }

    @GetMapping("/privacy/exports/{id}")
    public ResponseEntity<UserDataExport> getMyExport(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID id
    ) {
        return ResponseEntity.ok(dataLifecycleService.getExport(
            userId, authorizationPort.isPlatformAdmin(auth), id
        ));
    }

    @PostMapping("/privacy/deletions")
    public ResponseEntity<DeletionRequest> submitDeletion(
        @CurrentUser UUID userId, @Valid @RequestBody SubmitDeletionRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            dataLifecycleService.submitDeletionRequest(userId, req.organizationId(), req.scope(), req.reason())
        );
    }

    @GetMapping("/privacy/deletions")
    public ResponseEntity<List<DeletionRequest>> listMyDeletions(@CurrentUser UUID userId) {
        return ResponseEntity.ok(dataLifecycleService.listMyDeletionRequests(userId));
    }

    @PostMapping("/privacy/deletions/{id}/review")
    public ResponseEntity<DeletionRequest> reviewDeletion(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID id,
        @Valid @RequestBody ReviewDeletionRequest req
    ) {
        return ResponseEntity.ok(dataLifecycleService.reviewDeletionRequest(
            userId, authorizationPort.isPlatformAdmin(auth), id, req.lifecycleStatus(), req.decisionNotes()
        ));
    }

    @GetMapping("/classifications")
    public ResponseEntity<List<DataClassificationPolicy>> listDataClassifications(
        @CurrentUser UUID userId, Authentication auth, @RequestParam UUID organizationId
    ) {
        return ResponseEntity.ok(culturalGovernanceService.listDataClassifications(
            userId, authorizationPort.isPlatformAdmin(auth), organizationId
        ));
    }

    @GetMapping("/reliability/dead-letters")
    public ResponseEntity<List<JobDeadLetter>> listDeadLetters(@CurrentUser UUID userId, Authentication auth) {
        return ResponseEntity.ok(reliabilityService.listUnresolvedDeadLetters(
            userId, authorizationPort.isPlatformAdmin(auth)
        ));
    }

    @PostMapping("/reliability/dead-letters/{id}/resolve")
    public ResponseEntity<JobDeadLetter> resolveDeadLetter(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID id
    ) {
        return ResponseEntity.ok(reliabilityService.resolveDeadLetter(
            userId, authorizationPort.isPlatformAdmin(auth), id
        ));
    }

    @GetMapping("/reliability/workers")
    public ResponseEntity<List<WorkerHeartbeat>> listWorkers(@CurrentUser UUID userId, Authentication auth) {
        return ResponseEntity.ok(reliabilityService.listHeartbeats(
            userId, authorizationPort.isPlatformAdmin(auth)
        ));
    }

    @GetMapping("/backups/verifications")
    public ResponseEntity<List<BackupVerificationRun>> listBackupVerifications(
        @CurrentUser UUID userId, Authentication auth
    ) {
        return ResponseEntity.ok(reliabilityService.listBackupVerifications(
            userId, authorizationPort.isPlatformAdmin(auth)
        ));
    }

    @PostMapping("/backups/verifications")
    public ResponseEntity<BackupVerificationRun> recordBackupVerification(
        @CurrentUser UUID userId, Authentication auth, @Valid @RequestBody RecordBackupVerificationRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reliabilityService.recordBackupVerification(
            userId, authorizationPort.isPlatformAdmin(auth),
            req.backupLabel(), req.targetDatabase(), req.passed(), req.recordCountVerified(),
            req.checksumVerified(), req.rpoMinutes(), req.rtoSeconds(), req.durationMs(), req.notes()
        ));
    }

    public record UpsertRightsRequest(
        @NotNull UUID archiveRecordId,
        @NotNull UUID organizationId,
        @NotBlank String recordVisibility,
        boolean mediaViewAllowed,
        boolean mediaDownloadAllowed,
        boolean mediaReproduceAllowed,
        boolean translateAllowed,
        boolean aiIndexAllowed,
        boolean aiProcessAllowed,
        boolean preciseLocationAllowed,
        boolean exportAllowed,
        boolean commercialUseAllowed
    ) {}

    public record CreateConsentRequest(
        @NotNull UUID organizationId,
        UUID archiveRecordId,
        UUID mediaAssetId,
        @NotBlank @Size(max = 250) String subjectName,
        @Size(max = 250) String representativeName,
        @NotBlank @Size(max = 150) String purpose,
        @NotBlank @Size(max = 1000) String scope,
        List<String> authorizedUsages,
        @Size(max = 500) String evidenceReference,
        Instant consentDate,
        Instant expiresAt
    ) {}

    public record RevokeConsentRequest(@Size(max = 500) String reason) {}

    public record SubmitRestrictionRequest(
        @NotNull UUID organizationId,
        @NotNull UUID archiveRecordId,
        @NotBlank @Size(max = 2000) String concernSummary,
        @NotNull RestrictionLevel requestedRestrictionLevel
    ) {}

    public record ReviewRestrictionRequest(boolean approve, @Size(max = 1000) String rationale) {}

    public record SubmitDeletionRequest(
        UUID organizationId,
        @NotNull DeletionScope scope,
        @Size(max = 1000) String reason
    ) {}

    public record ReviewDeletionRequest(
        @NotNull DataLifecycleStatus lifecycleStatus,
        @Size(max = 1000) String decisionNotes
    ) {}

    public record RecordBackupVerificationRequest(
        @NotBlank String backupLabel,
        @NotBlank String targetDatabase,
        boolean passed,
        long recordCountVerified,
        boolean checksumVerified,
        Integer rpoMinutes,
        Integer rtoSeconds,
        long durationMs,
        String notes
    ) {}
}
