package com.echoarchive.governance;

import com.echoarchive.archive.domain.model.ArchiveRecord;
import com.echoarchive.archive.domain.repository.ArchiveRecordRepository;
import com.echoarchive.audit.domain.repository.AuditLogRepository;
import com.echoarchive.collection.domain.repository.AccessControlRepository;
import com.echoarchive.governance.application.CulturalGovernanceService;
import com.echoarchive.governance.application.DataLifecycleService;
import com.echoarchive.governance.application.WorkerReliabilityAndBackupService;
import com.echoarchive.governance.config.HardeningProperties;
import com.echoarchive.governance.domain.model.GovernanceModels.*;
import com.echoarchive.governance.domain.port.GovernanceRepository;
import com.echoarchive.governance.domain.port.GovernanceRepository.DeletionExecutionCounts;
import com.echoarchive.governance.infrastructure.security.LiveResourceAuthorizationService;
import com.echoarchive.identity.domain.repository.UserProfileRepository;
import com.echoarchive.interoperability.domain.port.InteroperabilityAuthorizationPort;
import com.echoarchive.media.domain.repository.MediaAssetRepository;
import com.echoarchive.organization.domain.repository.OrganizationMembershipRepository;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ResourceAuthorizationAndGovernanceTest {

    @Test
    void separatesPublicVisibilityFromDownloadAiAndConsentRights() {
        ArchiveRecordRepository archiveRepo = mock(ArchiveRecordRepository.class);
        AccessControlRepository aclRepo = mock(AccessControlRepository.class);
        OrganizationMembershipRepository memRepo = mock(OrganizationMembershipRepository.class);
        UserProfileRepository userRepo = mock(UserProfileRepository.class);
        MediaAssetRepository mediaRepo = mock(MediaAssetRepository.class);
        GovernanceRepository govRepo = mock(GovernanceRepository.class);
        JdbcTemplate jdbc = mock(JdbcTemplate.class);

        UUID viewerId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        UUID recordId = UUID.randomUUID();

        ArchiveRecord pubRecord = ArchiveRecord.builder()
            .id(recordId).organizationId(orgId).collectionId(UUID.randomUUID())
            .title("Public Sacred Oral History").slug("s").categoryId(UUID.randomUUID())
            .primaryLanguageId(UUID.randomUUID()).visibility(ArchiveRecord.Visibility.PUBLIC)
            .status(ArchiveRecord.Status.PUBLISHED).build();
        when(archiveRepo.findById(recordId)).thenReturn(Optional.of(pubRecord));
        when(userRepo.findById(viewerId)).thenReturn(Optional.empty());
        when(memRepo.findByOrganizationIdAndUserId(orgId, viewerId)).thenReturn(Optional.empty());
        when(jdbc.queryForList(anyString(), eq(String.class), any())).thenReturn(List.of());
        when(jdbc.queryForObject(anyString(), eq(Integer.class), any())).thenReturn(0);

        // Policy allows viewing metadata, forbids media download & AI indexing & commercial use
        when(govRepo.findCulturalRightsPolicy(recordId)).thenReturn(Optional.of(new CulturalRightsPolicy(
            recordId, orgId, "PUBLIC", true, false, false, false, false, false, false, false, false,
            1, UUID.randomUUID(), Instant.now()
        )));
        when(govRepo.findConsentsByRecord(recordId)).thenReturn(List.of());

        LiveResourceAuthorizationService authSvc = new LiveResourceAuthorizationService(
            archiveRepo, aclRepo, memRepo, userRepo, mediaRepo, govRepo, jdbc
        );

        assertTrue(authSvc.canReadRecord(viewerId, false, recordId));
        assertFalse(authSvc.hasRightForRecord(viewerId, false, recordId, CulturalRight.MEDIA_DOWNLOAD));
        assertFalse(authSvc.canUseForAiIndexing(viewerId, false, recordId));
        assertFalse(authSvc.canViewPreciseLocation(viewerId, false, UUID.randomUUID()));

        // Revoked consent immediately overrides AI & export rights even if policy had AI enabled
        when(govRepo.findCulturalRightsPolicy(recordId)).thenReturn(Optional.of(new CulturalRightsPolicy(
            recordId, orgId, "PUBLIC", true, true, true, true, true, true, false, true, false,
            2, UUID.randomUUID(), Instant.now()
        )));
        when(govRepo.findConsentsByRecord(recordId)).thenReturn(List.of(new ConsentRecord(
            UUID.randomUUID(), orgId, recordId, null, "Elder Speaker", null, "Oral History", "Scope",
            List.of("ARCHIVE"), null, Instant.now(), null, Instant.now(), "Community revoked consent",
            ConsentStatus.REVOKED, UUID.randomUUID(), Instant.now()
        )));
        assertFalse(authSvc.canUseForAiIndexing(viewerId, false, recordId));
        assertFalse(authSvc.hasRightForRecord(viewerId, false, recordId, CulturalRight.CONTENT_EXPORT));
    }

    @Test
    void enforcesPreservationSafeDeletionIdorProtectionAndDeadLetterClassification() {
        GovernanceRepository repo = mock(GovernanceRepository.class);
        InteroperabilityAuthorizationPort authPort = mock(InteroperabilityAuthorizationPort.class);
        AuditLogRepository auditRepo = mock(AuditLogRepository.class);

        UUID owner = UUID.randomUUID();
        UUID attacker = UUID.randomUUID();
        UUID reviewer = UUID.randomUUID();
        UUID exportId = UUID.randomUUID();
        UUID delReqId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();

        when(repo.findUserDataExportById(exportId)).thenReturn(Optional.of(new UserDataExport(
            exportId, owner, "COMPLETED", Map.of("profile", "ok"), 1, Instant.now().plusSeconds(3600), Instant.now()
        )));

        DataLifecycleService lifecycle = new DataLifecycleService(repo, authPort, auditRepo);
        assertThrows(AccessDeniedException.class, () -> lifecycle.getExport(attacker, false, exportId));
        assertDoesNotThrow(() -> lifecycle.getExport(owner, false, exportId));

        when(repo.findDeletionRequestById(delReqId)).thenReturn(Optional.of(new DeletionRequest(
            delReqId, owner, orgId, DeletionScope.USER_ACCOUNT, "Leaving platform",
            DataLifecycleStatus.REVIEW_REQUIRED, 0, 0, null, null, null, Instant.now(), Instant.now()
        )));
        when(repo.executePreservationSafeUserAnonymization(owner, orgId))
            .thenReturn(new DeletionExecutionCounts(12, 2));
        when(repo.updateDeletionLifecycle(eq(delReqId), eq(DataLifecycleStatus.ANONYMIZED), eq(12), eq(2), eq(reviewer), any()))
            .thenAnswer(inv -> new DeletionRequest(
                delReqId, owner, orgId, DeletionScope.USER_ACCOUNT, "Leaving platform",
                DataLifecycleStatus.ANONYMIZED, 12, 2, reviewer, "Preserved institutional records",
                Instant.now(), Instant.now(), Instant.now()
            ));

        DeletionRequest reviewed = lifecycle.reviewDeletionRequest(
            reviewer, false, delReqId, DataLifecycleStatus.ANONYMIZED, "Preserved institutional records"
        );
        assertEquals(DataLifecycleStatus.ANONYMIZED, reviewed.lifecycleStatus());
        assertEquals(12, reviewed.preservedArchiveCount());

        // Worker failure classification & redaction
        WorkerReliabilityAndBackupService workerSvc = new WorkerReliabilityAndBackupService(
            repo, authPort, new HardeningProperties()
        );
        var permanent = workerSvc.classifyFailure(new IllegalArgumentException("Bad payload"));
        assertEquals(FailureClassification.PERMANENT_VALIDATION, permanent);
        assertFalse(workerSvc.shouldRetry(permanent, 1));

        when(repo.saveDeadLetter(any())).thenAnswer(inv -> inv.getArgument(0));
        JobDeadLetter dlq = workerSvc.sendToDeadLetter(
            "interoperability", UUID.randomUUID(), "echoarchive.integration.harvest",
            new RuntimeException("Failed with Bearer secret-token-999"), 3, "trace-1"
        );
        assertFalse(dlq.errorSummary().contains("secret-token-999"));
    }
}
