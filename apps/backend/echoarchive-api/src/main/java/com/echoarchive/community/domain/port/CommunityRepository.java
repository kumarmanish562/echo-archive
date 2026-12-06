package com.echoarchive.community.domain.port;

import com.echoarchive.community.domain.model.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommunityRepository {

    CommunityProfile upsertProfile(CommunityProfile profile);

    Optional<CommunityProfile> findProfileByUserId(UUID userId);

    CommunityProfile.ReputationSummary computeReputationSummary(UUID userId);

    void recordReputationEvent(UUID userId, UUID organizationId, String eventType, int points, UUID sourceId);

    Discussion createDiscussion(Discussion discussion);

    Optional<Discussion> findDiscussionById(UUID id);

    List<Discussion> listDiscussions(UUID viewerUserId, boolean isPlatformAdmin, UUID organizationId, UUID archiveRecordId, DiscussionCategory category, DiscussionStatus status, int page, int size);

    Discussion updateDiscussion(Discussion discussion);

    DiscussionComment addComment(DiscussionComment comment);

    Optional<DiscussionComment> findCommentById(UUID commentId);

    List<DiscussionComment> listCommentsByDiscussion(UUID discussionId, int page, int size);

    DiscussionComment updateComment(DiscussionComment comment);

    void followDiscussion(UUID discussionId, UUID userId);

    void unfollowDiscussion(UUID discussionId, UUID userId);

    List<UUID> findDiscussionFollowerIds(UUID discussionId);

    Annotation createAnnotation(Annotation annotation);

    Optional<Annotation> findAnnotationById(UUID id);

    List<Annotation> listAnnotationsByRecord(UUID archiveRecordId, AnnotationStatus statusFilter, int page, int size);

    Annotation updateAnnotation(Annotation annotation);

    int markStaleAnnotationsForRecord(UUID archiveRecordId, int currentRecordVersion);

    KnowledgeContribution createContribution(KnowledgeContribution contribution);

    Optional<KnowledgeContribution> findContributionById(UUID id);

    Optional<KnowledgeContribution> findContributionByIdempotencyKey(UUID contributorId, String idempotencyKey);

    List<KnowledgeContribution> listContributionsForUser(UUID contributorId, UUID organizationId, ContributionStatus status, int page, int size);

    List<KnowledgeContribution> listReviewQueue(UUID organizationId, ContributionStatus status, int page, int size);

    KnowledgeContribution updateContribution(KnowledgeContribution contribution);

    ContributionReview saveReview(ContributionReview review);

    List<ContributionReview> listReviewsForContribution(UUID contributionId);

    void appendContributionHistory(ContributionHistoryEntry entry);

    List<ContributionHistoryEntry> listContributionHistory(UUID contributionId);

    ModerationReport createReport(ModerationReport report);

    Optional<ModerationReport> findReportById(UUID id);

    List<ModerationReport> listReports(UUID organizationId, ReportStatus status, int page, int size);

    ModerationReport updateReportStatus(UUID reportId, ReportStatus status, UUID moderatorId);

    ModerationAction saveModerationAction(ModerationAction action);

    void applyModerationContentState(ReportTargetType targetType, UUID targetId, ModerationActionType action);

    CommunityNotification saveNotification(CommunityNotification notification);

    List<CommunityNotification> listNotifications(UUID userId, boolean unreadOnly, int page, int size);

    void markNotificationRead(UUID notificationId, UUID userId);

    void markAllNotificationsRead(UUID userId);

    NotificationPreferences getNotificationPreferences(UUID userId);

    NotificationPreferences saveNotificationPreferences(NotificationPreferences prefs);
}
