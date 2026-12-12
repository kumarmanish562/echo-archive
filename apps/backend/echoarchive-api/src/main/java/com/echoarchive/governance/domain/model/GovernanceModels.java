package com.echoarchive.governance.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class GovernanceModels {

    private GovernanceModels() {}

    public enum DataClassification { PUBLIC, INTERNAL, RESTRICTED, SENSITIVE, SECRET }

    public enum CulturalRight {
        RECORD_VISIBILITY,
        MEDIA_VIEW,
        MEDIA_DOWNLOAD,
        MEDIA_REPRODUCE,
        CONTENT_TRANSLATE,
        CONTENT_AI_INDEX,
        CONTENT_AI_PROCESS,
        LOCATION_PRECISE_DISCLOSURE,
        CONTENT_EXPORT,
        CONTENT_COMMERCIAL_USE
    }

    public enum ConsentStatus { ACTIVE, EXPIRED, REVOKED }

    public enum RestrictionLevel {
        SACRED_RESTRICTED,
        COMMUNITY_ONLY,
        DISABLE_AI_PROCESSING,
        HIDE_PRECISE_LOCATION,
        REVOKE_PUBLIC_EXPORT
    }

    public enum RestrictionRequestStatus { SUBMITTED, UNDER_REVIEW, APPROVED, REJECTED }

    public enum DeletionScope { USER_ACCOUNT, USER_PROFILE_ONLY, SPECIFIC_CONTRIBUTIONS }

    public enum DataLifecycleStatus {
        ACTIVE, REVIEW_REQUIRED, RETAINED, RESTRICTED, ANONYMIZED, DELETION_PENDING, PURGED
    }

    public enum FailureClassification { TRANSIENT, PERMANENT_VALIDATION, TIMEOUT, RESOURCE_UNAVAILABLE }

    public enum WorkerStatus { IDLE, PROCESSING, STALLED, STOPPED }

    public record DataClassificationPolicy(
        String resourceType,
        DataClassification classification,
        int retentionDays,
        boolean encryptionRequired,
        String ownerRole,
        List<String> permittedPurposes,
        Instant updatedAt
    ) {}

    public record CulturalRightsPolicy(
        UUID archiveRecordId,
        UUID organizationId,
        String recordVisibility,
        boolean mediaViewAllowed,
        boolean mediaDownloadAllowed,
        boolean mediaReproduceAllowed,
        boolean translateAllowed,
        boolean aiIndexAllowed,
        boolean aiProcessAllowed,
        boolean preciseLocationAllowed,
        boolean exportAllowed,
        boolean commercialUseAllowed,
        int policyVersion,
        UUID updatedBy,
        Instant updatedAt
    ) {}

    public record ConsentRecord(
        UUID id,
        UUID organizationId,
        UUID archiveRecordId,
        UUID mediaAssetId,
        String subjectName,
        String representativeName,
        String purpose,
        String scope,
        List<String> authorizedUsages,
        String evidenceReference,
        Instant consentDate,
        Instant expiresAt,
        Instant revokedAt,
        String revocationReason,
        ConsentStatus status,
        UUID createdBy,
        Instant createdAt
    ) {}

    public record CulturalRestrictionRequest(
        UUID id,
        UUID organizationId,
        UUID archiveRecordId,
        UUID requestedBy,
        String concernSummary,
        RestrictionLevel requestedRestrictionLevel,
        RestrictionRequestStatus status,
        UUID reviewedBy,
        String decisionRationale,
        Instant reviewedAt,
        Instant createdAt
    ) {}

    public record UserDataExport(
        UUID id,
        UUID userId,
        String status,
        Map<String, Object> payloadJson,
        int recordCount,
        Instant expiresAt,
        Instant createdAt
    ) {}

    public record DeletionRequest(
        UUID id,
        UUID userId,
        UUID organizationId,
        DeletionScope scope,
        String reason,
        DataLifecycleStatus lifecycleStatus,
        int preservedArchiveCount,
        int anonymizedRecordsCount,
        UUID reviewerId,
        String decisionNotes,
        Instant reviewedAt,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record JobDeadLetter(
        UUID id,
        String sourceModule,
        UUID jobId,
        String topic,
        FailureClassification failureClassification,
        int attemptCount,
        String errorSummary,
        String correlationId,
        boolean resolved,
        UUID resolvedBy,
        Instant createdAt,
        Instant resolvedAt
    ) {}

    public record WorkerHeartbeat(
        String workerName,
        UUID jobId,
        WorkerStatus status,
        Instant leaseExpiresAt,
        Instant lastHeartbeatAt
    ) {}

    public record BackupVerificationRun(
        UUID id,
        String backupLabel,
        String targetDatabase,
        String status,
        long recordCountVerified,
        boolean checksumVerified,
        Integer rpoMinutes,
        Integer rtoSeconds,
        long durationMs,
        String notes,
        UUID executedBy,
        Instant createdAt
    ) {}
}
