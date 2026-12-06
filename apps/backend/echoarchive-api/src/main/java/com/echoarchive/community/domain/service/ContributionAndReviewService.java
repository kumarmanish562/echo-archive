package com.echoarchive.community.domain.service;

import com.echoarchive.community.config.CommunityProperties;
import com.echoarchive.community.domain.model.*;
import com.echoarchive.community.domain.port.ArchiveIntegrationPort;
import com.echoarchive.community.domain.port.CommunityAuthorizationPort;
import com.echoarchive.community.domain.port.CommunityEventPublisher;
import com.echoarchive.community.domain.port.CommunityRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

/**
 * Coordinates the community knowledge contribution lifecycle:
 * DRAFT -> SUBMITTED -> UNDER_REVIEW -> APPROVED / REJECTED / NEEDS_CLARIFICATION / WITHDRAWN.
 * Integrates approved updates exclusively through ArchiveIntegrationPort so original
 * archive versions and contributor attribution remain intact.
 */
@Service
public class ContributionAndReviewService {

    private final CommunityRepository repository;
    private final CommunityAuthorizationPort authorizationPort;
    private final ArchiveIntegrationPort archivePort;
    private final CommunityNotificationService notificationService;
    private final CommunityEventPublisher eventPublisher;
    private final CommunityProperties properties;

    public ContributionAndReviewService(
        CommunityRepository repository,
        CommunityAuthorizationPort authorizationPort,
        ArchiveIntegrationPort archivePort,
        CommunityNotificationService notificationService,
        CommunityEventPublisher eventPublisher,
        CommunityProperties properties
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.archivePort = archivePort;
        this.notificationService = notificationService;
        this.eventPublisher = eventPublisher;
        this.properties = properties;
    }

    @Transactional
    public KnowledgeContribution createContribution(
        UUID userId,
        boolean platformAdmin,
        UUID archiveRecordId,
        ContributionType type,
        String title,
        Map<String, Object> proposedContent,
        List<Map<String, Object>> supportingReferences,
        boolean submitImmediately,
        String idempotencyKey
    ) {
        authorizationPort.assertCanCreateInRecord(userId, archiveRecordId, "community.contribution.create", platformAdmin);
        if (title == null || title.isBlank() || title.trim().length() > properties.getMaxDiscussionTitleLength()) {
            throw new IllegalArgumentException("Contribution title must be 1.." + properties.getMaxDiscussionTitleLength() + " characters");
        }

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Optional<KnowledgeContribution> existing = repository.findContributionByIdempotencyKey(userId, idempotencyKey.trim());
            if (existing.isPresent()) {
                return existing.get();
            }
        }

        var record = archivePort.getRecordMetadata(archiveRecordId);
        Instant now = Instant.now();
        ContributionStatus initialStatus = submitImmediately ? ContributionStatus.SUBMITTED : ContributionStatus.DRAFT;

        KnowledgeContribution created = repository.createContribution(new KnowledgeContribution(
            UUID.randomUUID(),
            record.organizationId(),
            archiveRecordId,
            userId,
            type != null ? type : ContributionType.CULTURAL_CONTEXT,
            title.trim(),
            proposedContent != null ? proposedContent : Map.of(),
            supportingReferences != null ? supportingReferences : List.of(),
            record.versionNumber(),
            null,
            initialStatus,
            idempotencyKey == null || idempotencyKey.isBlank() ? null : idempotencyKey.trim(),
            0L,
            submitImmediately ? now : null,
            now,
            now
        ));

        repository.appendContributionHistory(new ContributionHistoryEntry(
            UUID.randomUUID(), created.id(), userId, null, initialStatus,
            submitImmediately ? "Contribution created and submitted for review" : "Draft created", now
        ));

        if (submitImmediately) {
            notifyAndPublishSubmission(created);
        }
        return created;
    }

    @Transactional
    public KnowledgeContribution updateDraft(
        UUID contributionId,
        UUID userId,
        String title,
        Map<String, Object> proposedContent,
        List<Map<String, Object>> supportingReferences
    ) {
        authorizationPort.assertUserActive(userId);
        KnowledgeContribution existing = getByIdOrThrow(contributionId);
        if (!existing.contributorId().equals(userId)) {
            throw new AccessDeniedException("Only the contributor can modify this proposal");
        }
        if (existing.status() != ContributionStatus.DRAFT && existing.status() != ContributionStatus.NEEDS_CLARIFICATION) {
            throw new CommunityConflictException("Contribution in status " + existing.status() + " cannot be modified");
        }

        KnowledgeContribution updated = repository.updateContribution(new KnowledgeContribution(
            existing.id(), existing.organizationId(), existing.archiveRecordId(), existing.contributorId(),
            existing.contributionType(),
            title != null && !title.isBlank() ? title.trim() : existing.title(),
            proposedContent != null ? proposedContent : existing.proposedContent(),
            supportingReferences != null ? supportingReferences : existing.supportingReferences(),
            existing.baseRecordVersion(), existing.appliedRecordVersion(), existing.status(),
            existing.idempotencyKey(), existing.version(), existing.submittedAt(), existing.createdAt(), Instant.now()
        ));

        repository.appendContributionHistory(new ContributionHistoryEntry(
            UUID.randomUUID(), existing.id(), userId, existing.status(), existing.status(), "Proposal content updated", Instant.now()
        ));
        return updated;
    }

    @Transactional
    public KnowledgeContribution submit(UUID contributionId, UUID userId) {
        authorizationPort.assertUserActive(userId);
        KnowledgeContribution existing = getByIdOrThrow(contributionId);
        if (!existing.contributorId().equals(userId)) {
            throw new AccessDeniedException("Only the contributor can submit this proposal");
        }
        if (existing.status() != ContributionStatus.DRAFT && existing.status() != ContributionStatus.NEEDS_CLARIFICATION) {
            throw new CommunityConflictException("Only DRAFT or NEEDS_CLARIFICATION contributions can be submitted");
        }
        Instant now = Instant.now();
        KnowledgeContribution saved = repository.updateContribution(new KnowledgeContribution(
            existing.id(), existing.organizationId(), existing.archiveRecordId(), existing.contributorId(),
            existing.contributionType(), existing.title(), existing.proposedContent(), existing.supportingReferences(),
            existing.baseRecordVersion(), existing.appliedRecordVersion(), ContributionStatus.SUBMITTED,
            existing.idempotencyKey(), existing.version(), now, existing.createdAt(), now
        ));
        repository.appendContributionHistory(new ContributionHistoryEntry(
            UUID.randomUUID(), existing.id(), userId, existing.status(), ContributionStatus.SUBMITTED,
            "Submitted for community/archivist review", now
        ));
        notifyAndPublishSubmission(saved);
        return saved;
    }

    @Transactional
    public KnowledgeContribution withdraw(UUID contributionId, UUID userId) {
        authorizationPort.assertUserActive(userId);
        KnowledgeContribution existing = getByIdOrThrow(contributionId);
        if (!existing.contributorId().equals(userId)) {
            throw new AccessDeniedException("Only the contributor can withdraw this proposal");
        }
        if (existing.status() == ContributionStatus.APPROVED || existing.status() == ContributionStatus.REJECTED) {
            throw new CommunityConflictException("Decided contributions cannot be withdrawn");
        }
        Instant now = Instant.now();
        KnowledgeContribution saved = repository.updateContribution(new KnowledgeContribution(
            existing.id(), existing.organizationId(), existing.archiveRecordId(), existing.contributorId(),
            existing.contributionType(), existing.title(), existing.proposedContent(), existing.supportingReferences(),
            existing.baseRecordVersion(), existing.appliedRecordVersion(), ContributionStatus.WITHDRAWN,
            existing.idempotencyKey(), existing.version(), existing.submittedAt(), existing.createdAt(), now
        ));
        repository.appendContributionHistory(new ContributionHistoryEntry(
            UUID.randomUUID(), existing.id(), userId, existing.status(), ContributionStatus.WITHDRAWN,
            "Withdrawn by contributor", now
        ));
        return saved;
    }

    public List<KnowledgeContribution> listContributions(UUID userId, boolean platformAdmin, UUID organizationId, ContributionStatus status, int page, int size) {
        authorizationPort.assertUserActive(userId);
        if (organizationId != null && !platformAdmin && !authorizationPort.isMemberOfOrganization(userId, organizationId)) {
            throw new AccessDeniedException("User cannot access contributions for organization " + organizationId);
        }
        return repository.listContributionsForUser(userId, organizationId, status, Math.max(0, page), Math.max(1, Math.min(size, 50)));
    }

    public KnowledgeContribution getContribution(UUID contributionId, UUID userId, boolean platformAdmin) {
        authorizationPort.assertUserActive(userId);
        KnowledgeContribution c = getByIdOrThrow(contributionId);
        if (c.contributorId().equals(userId) || platformAdmin) {
            return c;
        }
        authorizationPort.assertCanAccessArchiveRecord(userId, c.archiveRecordId(), false);
        if (c.status() == ContributionStatus.DRAFT) {
            throw new AccessDeniedException("Unpublished contributor drafts are private");
        }
        return c;
    }

    public List<KnowledgeContribution> listReviewQueue(UUID organizationId, UUID userId, boolean platformAdmin, ContributionStatus status, int page, int size) {
        authorizationPort.assertCanReviewOrganization(userId, organizationId, platformAdmin);
        return repository.listReviewQueue(organizationId, status, Math.max(0, page), Math.max(1, Math.min(size, 50)));
    }

    public List<ContributionReview> listReviews(UUID contributionId, UUID userId, boolean platformAdmin) {
        getContribution(contributionId, userId, platformAdmin);
        return repository.listReviewsForContribution(contributionId);
    }

    public List<ContributionHistoryEntry> listHistory(UUID contributionId, UUID userId, boolean platformAdmin) {
        getContribution(contributionId, userId, platformAdmin);
        return repository.listContributionHistory(contributionId);
    }

    @Transactional
    public ContributionReview reviewContribution(
        UUID contributionId,
        UUID reviewerId,
        boolean platformAdmin,
        ReviewDecision decision,
        String reviewComment
    ) {
        authorizationPort.assertUserActive(reviewerId);
        KnowledgeContribution existing = getByIdOrThrow(contributionId);
        authorizationPort.assertCanReviewOrganization(reviewerId, existing.organizationId(), platformAdmin);

        if (!properties.isAllowSelfApproval() && reviewerId.equals(existing.contributorId())) {
            throw new AccessDeniedException("Contributors cannot review or approve their own contributions");
        }
        if (existing.status() != ContributionStatus.SUBMITTED
            && existing.status() != ContributionStatus.UNDER_REVIEW
            && existing.status() != ContributionStatus.NEEDS_CLARIFICATION) {
            throw new CommunityConflictException("Contribution in status " + existing.status() + " is not open for review");
        }
        if (reviewComment == null || reviewComment.isBlank()) {
            throw new IllegalArgumentException("Reviewer comment/rationale is required");
        }

        ContributionStatus nextStatus = switch (decision) {
            case APPROVE -> ContributionStatus.APPROVED;
            case REJECT -> ContributionStatus.REJECTED;
            case REQUEST_CLARIFICATION -> ContributionStatus.NEEDS_CLARIFICATION;
            case REFER_TO_EXPERT -> ContributionStatus.UNDER_REVIEW;
            case MARK_AS_CONFLICTING -> ContributionStatus.CONFLICTING;
        };

        Integer appliedRecordVersion = existing.appliedRecordVersion();
        if (decision == ReviewDecision.APPROVE) {
            String proposedTitle = extractString(existing.proposedContent(), "title");
            String proposedDescription = extractString(existing.proposedContent(), "description");
            if (proposedDescription == null && existing.proposedContent().containsKey("note")) {
                var currentRec = archivePort.getRecordMetadata(existing.archiveRecordId());
                String baseDesc = currentRec.description() == null ? "" : currentRec.description();
                proposedDescription = (baseDesc + "\n\n[Community Contribution - Attributed]: " + existing.proposedContent().get("note")).trim();
            }
            appliedRecordVersion = archivePort.applyApprovedContribution(
                existing.archiveRecordId(),
                reviewerId,
                proposedTitle,
                proposedDescription,
                "Approved community contribution (" + existing.contributionType().name() + "): " + existing.title()
            );
            // Any earlier annotations bound to superseded record versions become STALE cleanly
            repository.markStaleAnnotationsForRecord(existing.archiveRecordId(), appliedRecordVersion);

            if (properties.isReputationEnabled()) {
                String repType = existing.contributionType() == ContributionType.TRANSLATION_SUGGESTION
                    ? "TRANSLATION_ACCEPTED" : "CONTRIBUTION_APPROVED";
                repository.recordReputationEvent(existing.contributorId(), existing.organizationId(), repType, 25, existing.id());
                repository.recordReputationEvent(reviewerId, existing.organizationId(), "REVIEW_COMPLETED", 5, existing.id());
            }
        }

        Instant now = Instant.now();
        repository.updateContribution(new KnowledgeContribution(
            existing.id(), existing.organizationId(), existing.archiveRecordId(), existing.contributorId(),
            existing.contributionType(), existing.title(), existing.proposedContent(), existing.supportingReferences(),
            existing.baseRecordVersion(), appliedRecordVersion, nextStatus, existing.idempotencyKey(),
            existing.version(), existing.submittedAt(), existing.createdAt(), now
        ));

        ContributionReview review = repository.saveReview(new ContributionReview(
            UUID.randomUUID(), existing.id(), reviewerId, decision, reviewComment.trim(), now
        ));

        repository.appendContributionHistory(new ContributionHistoryEntry(
            UUID.randomUUID(), existing.id(), reviewerId, existing.status(), nextStatus,
            "Reviewer decision: " + decision.name() + " - " + reviewComment.trim(), now
        ));

        String notifType = switch (nextStatus) {
            case APPROVED -> "CONTRIBUTION_APPROVED";
            case REJECTED -> "CONTRIBUTION_REJECTED";
            case NEEDS_CLARIFICATION -> "CONTRIBUTION_NEEDS_CLARIFICATION";
            default -> "REVIEW_ASSIGNED";
        };
        notificationService.notifyUser(
            existing.contributorId(),
            existing.organizationId(),
            notifType,
            "Contribution update: " + existing.title(),
            "Decision: " + decision.name(),
            "CONTRIBUTION",
            existing.id()
        );

        eventPublisher.publishOutboxAndAudit(
            "echoarchive.community.contribution.reviewed.v1",
            "COMMUNITY_CONTRIBUTION_REVIEWED",
            reviewerId,
            existing.organizationId(),
            "CONTRIBUTION",
            existing.id(),
            Map.of(
                "contributionId", existing.id().toString(),
                "contributorId", existing.contributorId().toString(),
                "decision", decision.name()
            )
        );
        return review;
    }

    private void notifyAndPublishSubmission(KnowledgeContribution created) {
        notificationService.notifyUser(
            created.contributorId(),
            created.organizationId(),
            "CONTRIBUTION_SUBMITTED",
            "Contribution submitted",
            "Your contribution \"" + created.title() + "\" is awaiting review.",
            "CONTRIBUTION",
            created.id()
        );
        eventPublisher.publishOutboxAndAudit(
            "echoarchive.community.contribution.submitted.v1",
            "COMMUNITY_CONTRIBUTION_SUBMITTED",
            created.contributorId(),
            created.organizationId(),
            "CONTRIBUTION",
            created.id(),
            Map.of("contributionId", created.id().toString(), "contributionType", created.contributionType().name())
        );
    }

    private KnowledgeContribution getByIdOrThrow(UUID id) {
        return repository.findContributionById(id)
            .orElseThrow(() -> new CommunityNotFoundException("Contribution not found: " + id));
    }

    private String extractString(Map<String, Object> map, String key) {
        if (map == null || map.get(key) == null) return null;
        String val = map.get(key).toString();
        return val.isBlank() ? null : val;
    }
}
