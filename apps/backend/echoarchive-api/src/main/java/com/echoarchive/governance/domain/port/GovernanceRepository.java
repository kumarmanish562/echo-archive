package com.echoarchive.governance.domain.port;

import com.echoarchive.governance.domain.model.GovernanceModels.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface GovernanceRepository {

    List<DataClassificationPolicy> findAllDataClassifications();

    CulturalRightsPolicy saveCulturalRightsPolicy(CulturalRightsPolicy policy);
    Optional<CulturalRightsPolicy> findCulturalRightsPolicy(UUID recordId);
    void applySearchAndAiRestriction(UUID archiveRecordId, UUID organizationId, boolean disableAi, boolean hidePublicSearch, String sensitivity, UUID actorId);

    ConsentRecord saveConsentRecord(ConsentRecord record);
    Optional<ConsentRecord> findConsentRecordById(UUID id);
    List<ConsentRecord> findConsentsByRecord(UUID archiveRecordId);
    List<ConsentRecord> findConsentsByOrganization(UUID organizationId);
    ConsentRecord revokeConsent(UUID consentId, String reason);

    CulturalRestrictionRequest saveRestrictionRequest(CulturalRestrictionRequest req);
    Optional<CulturalRestrictionRequest> findRestrictionRequestById(UUID id);
    List<CulturalRestrictionRequest> findRestrictionRequestsByOrganization(UUID organizationId);
    CulturalRestrictionRequest updateRestrictionDecision(UUID requestId, RestrictionRequestStatus status, UUID reviewerId, String rationale);

    UserDataExport saveUserDataExport(UserDataExport export);
    Optional<UserDataExport> findUserDataExportById(UUID id);
    List<UserDataExport> findUserDataExportsByUser(UUID userId);
    Map<String, Object> collectUserPersonalDataBundle(UUID userId);

    DeletionRequest saveDeletionRequest(DeletionRequest req);
    Optional<DeletionRequest> findDeletionRequestById(UUID id);
    List<DeletionRequest> findDeletionRequestsByUser(UUID userId);
    List<DeletionRequest> findDeletionRequestsByOrganization(UUID organizationId);
    DeletionRequest updateDeletionLifecycle(UUID requestId, DataLifecycleStatus status, int preservedArchives, int anonymizedCount, UUID reviewerId, String notes);
    DeletionExecutionCounts executePreservationSafeUserAnonymization(UUID userId, UUID organizationId);

    JobDeadLetter saveDeadLetter(JobDeadLetter deadLetter);
    List<JobDeadLetter> findUnresolvedDeadLetters(int limit);
    Optional<JobDeadLetter> findDeadLetterById(UUID id);
    JobDeadLetter markDeadLetterResolved(UUID id, UUID resolvedBy);

    WorkerHeartbeat saveWorkerHeartbeat(WorkerHeartbeat heartbeat);
    List<WorkerHeartbeat> findAllWorkerHeartbeats();
    int markExpiredLeasesAsStalled();

    BackupVerificationRun saveBackupVerification(BackupVerificationRun run);
    List<BackupVerificationRun> findRecentBackupVerifications(int limit);

    record DeletionExecutionCounts(int preservedArchiveCount, int anonymizedRecordsCount) {}
}
