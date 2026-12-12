package com.echoarchive.governance.application;

import com.echoarchive.governance.config.HardeningProperties;
import com.echoarchive.governance.domain.model.GovernanceModels.*;
import com.echoarchive.governance.domain.port.GovernanceRepository;
import com.echoarchive.governance.security.SensitiveLogRedactor;
import com.echoarchive.interoperability.domain.port.InteroperabilityAuthorizationPort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Provides worker lease/heartbeat monitoring, error classification (transient vs permanent validation),
 * dead-letter recording & recovery, and backup restoration audit recording.
 */
@Service
public class WorkerReliabilityAndBackupService {

    private final GovernanceRepository repository;
    private final InteroperabilityAuthorizationPort authorizationPort;
    private final HardeningProperties properties;

    public WorkerReliabilityAndBackupService(
        GovernanceRepository repository,
        InteroperabilityAuthorizationPort authorizationPort,
        HardeningProperties properties
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.properties = properties;
    }

    public FailureClassification classifyFailure(Throwable error) {
        if (error == null) {
            return FailureClassification.TRANSIENT;
        }
        if (error instanceof IllegalArgumentException || error instanceof SecurityException) {
            return FailureClassification.PERMANENT_VALIDATION;
        }
        String msg = error.getMessage() != null ? error.getMessage().toLowerCase() : "";
        if (msg.contains("timeout") || msg.contains("timed out")) {
            return FailureClassification.TIMEOUT;
        }
        if (msg.contains("unavailable") || msg.contains("connection refused")) {
            return FailureClassification.RESOURCE_UNAVAILABLE;
        }
        return FailureClassification.TRANSIENT;
    }

    public boolean shouldRetry(FailureClassification classification, int attemptCount) {
        if (classification == FailureClassification.PERMANENT_VALIDATION) {
            return false;
        }
        return attemptCount < properties.getReliability().getJobMaxAttempts();
    }

    @Transactional
    public JobDeadLetter sendToDeadLetter(
        String sourceModule,
        UUID jobId,
        String topic,
        Throwable error,
        int attemptCount,
        String correlationId
    ) {
        FailureClassification classification = classifyFailure(error);
        String safeError = SensitiveLogRedactor.redact(
            error != null && error.getMessage() != null ? error.getMessage() : "Unknown failure"
        );
        return repository.saveDeadLetter(new JobDeadLetter(
            UUID.randomUUID(), sourceModule, jobId, topic, classification, attemptCount,
            safeError, correlationId, false, null, Instant.now(), null
        ));
    }

    @Transactional
    public WorkerHeartbeat recordHeartbeat(String workerName, UUID jobId, WorkerStatus status) {
        Instant leaseExpiry = Instant.now().plusSeconds(Math.max(30, properties.getReliability().getHeartbeatTimeoutSeconds()));
        return repository.saveWorkerHeartbeat(new WorkerHeartbeat(workerName, jobId, status, leaseExpiry, Instant.now()));
    }

    @Scheduled(fixedDelay = 60000L)
    public int recoverExpiredWorkerLeases() {
        return repository.markExpiredLeasesAsStalled();
    }

    public List<WorkerHeartbeat> listHeartbeats(UUID userId, boolean platformAdmin) {
        authorizationPort.assertOrganizationPermission(userId, null, "governance.jobs.recover", platformAdmin);
        return repository.findAllWorkerHeartbeats();
    }

    public List<JobDeadLetter> listUnresolvedDeadLetters(UUID userId, boolean platformAdmin) {
        authorizationPort.assertOrganizationPermission(userId, null, "governance.jobs.recover", platformAdmin);
        return repository.findUnresolvedDeadLetters(100);
    }

    @Transactional
    public JobDeadLetter resolveDeadLetter(UUID userId, boolean platformAdmin, UUID deadLetterId) {
        authorizationPort.assertOrganizationPermission(userId, null, "governance.jobs.recover", platformAdmin);
        return repository.markDeadLetterResolved(deadLetterId, userId);
    }

    @Transactional
    public BackupVerificationRun recordBackupVerification(
        UUID userId, boolean platformAdmin, String backupLabel, String targetDatabase,
        boolean passed, long recordsVerified, boolean checksumVerified, Integer rpoMinutes, Integer rtoSeconds, long durationMs, String notes
    ) {
        authorizationPort.assertOrganizationPermission(userId, null, "governance.backup.verify", platformAdmin);
        return repository.saveBackupVerification(new BackupVerificationRun(
            UUID.randomUUID(), backupLabel, targetDatabase, passed ? "PASSED" : "FAILED",
            recordsVerified, checksumVerified, rpoMinutes, rtoSeconds, durationMs, notes, userId, Instant.now()
        ));
    }

    public List<BackupVerificationRun> listBackupVerifications(UUID userId, boolean platformAdmin) {
        authorizationPort.assertOrganizationPermission(userId, null, "governance.backup.verify", platformAdmin);
        return repository.findRecentBackupVerifications(50);
    }
}
