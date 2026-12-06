package com.echoarchive.community.domain.service;

import com.echoarchive.community.domain.model.*;
import com.echoarchive.community.domain.port.CommunityAuthorizationPort;
import com.echoarchive.community.domain.port.CommunityEventPublisher;
import com.echoarchive.community.domain.port.CommunityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ModerationService {

    private final CommunityRepository repository;
    private final CommunityAuthorizationPort authorizationPort;
    private final CommunityNotificationService notificationService;
    private final CommunityEventPublisher eventPublisher;

    public ModerationService(
        CommunityRepository repository,
        CommunityAuthorizationPort authorizationPort,
        CommunityNotificationService notificationService,
        CommunityEventPublisher eventPublisher
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.notificationService = notificationService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public ModerationReport submitReport(
        UUID reporterId,
        UUID organizationId,
        ReportTargetType targetType,
        UUID targetId,
        ReportReason reason,
        String description
    ) {
        authorizationPort.assertUserActive(reporterId);
        if (targetType == null || targetId == null || reason == null) {
            throw new IllegalArgumentException("targetType, targetId, and reason are required");
        }
        return repository.createReport(new ModerationReport(
            UUID.randomUUID(),
            organizationId,
            reporterId,
            targetType,
            targetId,
            reason,
            description != null ? description.trim() : "",
            ReportStatus.OPEN,
            null,
            Instant.now(),
            null
        ));
    }

    public List<ModerationReport> listReports(UUID organizationId, UUID moderatorId, boolean platformAdmin, ReportStatus status, int page, int size) {
        authorizationPort.assertCanModerateOrganization(moderatorId, organizationId, platformAdmin);
        return repository.listReports(organizationId, status, Math.max(0, page), Math.max(1, Math.min(size, 50)));
    }

    @Transactional
    public ModerationAction executeAction(
        UUID reportId,
        UUID moderatorId,
        boolean platformAdmin,
        ModerationActionType actionType,
        String rationale
    ) {
        authorizationPort.assertUserActive(moderatorId);
        ModerationReport report = repository.findReportById(reportId)
            .orElseThrow(() -> new CommunityNotFoundException("Moderation report not found: " + reportId));
        authorizationPort.assertCanModerateOrganization(moderatorId, report.organizationId(), platformAdmin);

        if (rationale == null || rationale.isBlank()) {
            throw new IllegalArgumentException("Moderation action rationale is required");
        }
        if (actionType == ModerationActionType.REMOVE_CONTENT
            && report.reason() == ReportReason.MISINFORMATION_CONCERN
            && rationale.trim().length() < 15) {
            throw new IllegalArgumentException("Removing content for misinformation concerns requires detailed moderator rationale distinguishing policy abuse from scholarly disagreement");
        }

        ReportStatus nextReportStatus = switch (actionType) {
            case DISMISS_REPORT -> ReportStatus.DISMISSED;
            case ESCALATE_TO_ADMIN -> ReportStatus.ESCALATED;
            default -> ReportStatus.RESOLVED;
        };

        repository.updateReportStatus(reportId, nextReportStatus, moderatorId);
        repository.applyModerationContentState(report.targetType(), report.targetId(), actionType);

        ModerationAction savedAction = repository.saveModerationAction(new ModerationAction(
            UUID.randomUUID(),
            reportId,
            moderatorId,
            actionType,
            rationale.trim(),
            Instant.now()
        ));

        // Notify reporter without revealing confidential details or reporter identity publicly
        notificationService.notifyUser(
            report.reporterId(),
            null,
            "MODERATION_ACTION",
            "Moderation report updated",
            "Your report has been reviewed (" + nextReportStatus.name() + ").",
            "REPORT",
            report.id()
        );

        eventPublisher.publishOutboxAndAudit(
            "echoarchive.community.moderation.action.v1",
            "COMMUNITY_MODERATION_ACTION",
            moderatorId,
            report.organizationId(),
            "MODERATION_REPORT",
            report.id(),
            Map.of("action", actionType.name(), "reportStatus", nextReportStatus.name())
        );
        return savedAction;
    }
}
