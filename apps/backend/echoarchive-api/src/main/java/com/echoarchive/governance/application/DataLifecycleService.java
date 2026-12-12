package com.echoarchive.governance.application;

import com.echoarchive.audit.domain.model.AuditLog;
import com.echoarchive.audit.domain.repository.AuditLogRepository;
import com.echoarchive.governance.domain.model.GovernanceModels.*;
import com.echoarchive.governance.domain.port.GovernanceRepository;
import com.echoarchive.interoperability.domain.port.InteroperabilityAuthorizationPort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Manages personal data exports and preservation-safe deletion requests.
 * Deleting a user account never blindly destroys institutionally preserved cultural archives.
 */
@Service
public class DataLifecycleService {

    private final GovernanceRepository repository;
    private final InteroperabilityAuthorizationPort authorizationPort;
    private final AuditLogRepository auditLogRepository;

    public DataLifecycleService(
        GovernanceRepository repository,
        InteroperabilityAuthorizationPort authorizationPort,
        AuditLogRepository auditLogRepository
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public UserDataExport exportPersonalData(UUID userId) {
        authorizationPort.assertUserActive(userId);
        Map<String, Object> bundle = repository.collectUserPersonalDataBundle(userId);
        int count = bundle.size();
        UserDataExport saved = repository.saveUserDataExport(new UserDataExport(
            UUID.randomUUID(),
            userId,
            "COMPLETED",
            bundle,
            count,
            Instant.now().plus(7, ChronoUnit.DAYS),
            Instant.now()
        ));
        auditLogRepository.save(AuditLog.builder()
            .id(UUID.randomUUID())
            .actorUserId(userId)
            .action("USER_DATA_EXPORT_GENERATED")
            .resourceType("USER_DATA_EXPORT")
            .resourceId(saved.id())
            .createdAt(Instant.now())
            .build());
        return saved;
    }

    public UserDataExport getExport(UUID userId, boolean platformAdmin, UUID exportId) {
        UserDataExport exp = repository.findUserDataExportById(exportId)
            .orElseThrow(() -> new IllegalArgumentException("User data export not found: " + exportId));
        if (!platformAdmin && !userId.equals(exp.userId())) {
            throw new AccessDeniedException("Users may only download their own personal data exports");
        }
        if (Instant.now().isAfter(exp.expiresAt())) {
            throw new AccessDeniedException("User data export has expired");
        }
        return exp;
    }

    public List<UserDataExport> listMyExports(UUID userId) {
        authorizationPort.assertUserActive(userId);
        return repository.findUserDataExportsByUser(userId);
    }

    @Transactional
    public DeletionRequest submitDeletionRequest(UUID userId, UUID organizationId, DeletionScope scope, String reason) {
        authorizationPort.assertUserActive(userId);
        DeletionRequest req = repository.saveDeletionRequest(new DeletionRequest(
            UUID.randomUUID(),
            userId,
            organizationId,
            scope,
            reason,
            DataLifecycleStatus.REVIEW_REQUIRED,
            0, 0, null, null, null, Instant.now(), Instant.now()
        ));
        auditLogRepository.save(AuditLog.builder()
            .id(UUID.randomUUID())
            .actorUserId(userId)
            .organizationId(organizationId)
            .action("DELETION_REQUEST_SUBMITTED")
            .resourceType("DELETION_REQUEST")
            .resourceId(req.id())
            .metadata(Map.of("scope", scope.name()))
            .createdAt(Instant.now())
            .build());
        return req;
    }

    @Transactional
    public DeletionRequest reviewDeletionRequest(
        UUID reviewerId, boolean platformAdmin, UUID requestId, DataLifecycleStatus decisionStatus, String notes
    ) {
        DeletionRequest existing = repository.findDeletionRequestById(requestId)
            .orElseThrow(() -> new IllegalArgumentException("Deletion request not found: " + requestId));
        if (!platformAdmin) {
            authorizationPort.assertOrganizationPermission(
                reviewerId, existing.organizationId(), "governance.privacy.deletion_review", false
            );
        }

        int preservedArchives = existing.preservedArchiveCount();
        int anonymizedCount = existing.anonymizedRecordsCount();

        if (decisionStatus == DataLifecycleStatus.ANONYMIZED || decisionStatus == DataLifecycleStatus.PURGED) {
            var counts = repository.executePreservationSafeUserAnonymization(existing.userId(), existing.organizationId());
            preservedArchives = counts.preservedArchiveCount();
            anonymizedCount = counts.anonymizedRecordsCount();
        }

        DeletionRequest updated = repository.updateDeletionLifecycle(
            requestId, decisionStatus, preservedArchives, anonymizedCount, reviewerId, notes
        );
        auditLogRepository.save(AuditLog.builder()
            .id(UUID.randomUUID())
            .actorUserId(reviewerId)
            .organizationId(existing.organizationId())
            .action("DELETION_REQUEST_REVIEWED")
            .resourceType("DELETION_REQUEST")
            .resourceId(requestId)
            .metadata(Map.of(
                "status", decisionStatus.name(),
                "preservedArchives", preservedArchives,
                "anonymizedRecords", anonymizedCount
            ))
            .createdAt(Instant.now())
            .build());
        return updated;
    }

    public List<DeletionRequest> listMyDeletionRequests(UUID userId) {
        authorizationPort.assertUserActive(userId);
        return repository.findDeletionRequestsByUser(userId);
    }
}
