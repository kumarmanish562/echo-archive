package com.echoarchive.community.infrastructure.persistence;

import com.echoarchive.community.domain.model.*;
import com.echoarchive.community.domain.model.CommunityProfile.ReputationSummary;
import com.echoarchive.community.domain.port.CommunityRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.*;

@Repository
public class JdbcCommunityRepository implements CommunityRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcCommunityRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public CommunityProfile upsertProfile(CommunityProfile p) {
        jdbcTemplate.update(
            """
            INSERT INTO community_profiles (
                id, user_id, display_name, bio, avatar_url,
                languages, areas_of_interest, expertise_areas, cultural_knowledge_areas, public_affiliations,
                profile_visibility, created_at, updated_at
            ) VALUES (
                ?, ?, ?, ?, ?,
                CAST(? AS jsonb), CAST(? AS jsonb), CAST(? AS jsonb), CAST(? AS jsonb), CAST(? AS jsonb),
                ?, NOW(), NOW()
            )
            ON CONFLICT (user_id) DO UPDATE SET
                display_name = EXCLUDED.display_name,
                bio = EXCLUDED.bio,
                avatar_url = EXCLUDED.avatar_url,
                languages = EXCLUDED.languages,
                areas_of_interest = EXCLUDED.areas_of_interest,
                expertise_areas = EXCLUDED.expertise_areas,
                cultural_knowledge_areas = EXCLUDED.cultural_knowledge_areas,
                public_affiliations = EXCLUDED.public_affiliations,
                profile_visibility = EXCLUDED.profile_visibility,
                updated_at = NOW()
            """,
            p.id(), p.userId(), p.displayName(), p.bio(), p.avatarUrl(),
            toJson(p.languages()), toJson(p.areasOfInterest()), toJson(p.expertiseAreas()),
            toJson(p.culturalKnowledgeAreas()), toJson(p.publicAffiliations()),
            p.profileVisibility().name()
        );
        return findProfileByUserId(p.userId()).orElse(p);
    }

    @Override
    public Optional<CommunityProfile> findProfileByUserId(UUID userId) {
        return jdbcTemplate.query(
            "SELECT * FROM community_profiles WHERE user_id = ?",
            profileMapper(),
            userId
        ).stream().findFirst();
    }

    @Override
    public ReputationSummary computeReputationSummary(UUID userId) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            """
            SELECT
                COALESCE(SUM(points), 0) AS total_points,
                COALESCE(SUM(CASE WHEN event_type IN ('CONTRIBUTION_APPROVED', 'TRANSLATION_ACCEPTED') THEN 1 ELSE 0 END), 0) AS approved_contribs,
                COALESCE(SUM(CASE WHEN event_type = 'HELPFUL_ANNOTATION' THEN 1 ELSE 0 END), 0) AS helpful_anns,
                COALESCE(SUM(CASE WHEN event_type = 'DISCUSSION_RESOLVED' THEN 1 ELSE 0 END), 0) AS resolved_disc,
                COALESCE(SUM(CASE WHEN event_type = 'REVIEW_COMPLETED' THEN 1 ELSE 0 END), 0) AS reviews_done
            FROM community_reputation_events WHERE user_id = ?
            """,
            userId
        );
        if (rows.isEmpty()) {
            return new ReputationSummary(0, 0, 0, 0, 0, "NEW_CONTRIBUTOR");
        }
        Map<String, Object> r = rows.get(0);
        int pts = ((Number) r.get("total_points")).intValue();
        return new ReputationSummary(
            pts,
            ((Number) r.get("approved_contribs")).longValue(),
            ((Number) r.get("helpful_anns")).longValue(),
            ((Number) r.get("resolved_disc")).longValue(),
            ((Number) r.get("reviews_done")).longValue(),
            ReputationSummary.computeLevel(pts)
        );
    }

    @Override
    public void recordReputationEvent(UUID userId, UUID organizationId, String eventType, int points, UUID sourceId) {
        jdbcTemplate.update(
            "INSERT INTO community_reputation_events (id, user_id, organization_id, event_type, points, source_id, created_at) VALUES (?, ?, ?, ?, ?, ?, NOW())",
            UUID.randomUUID(), userId, organizationId, eventType, points, sourceId
        );
    }

    @Override
    public Discussion createDiscussion(Discussion d) {
        jdbcTemplate.update(
            """
            INSERT INTO community_discussions (
                id, organization_id, collection_id, archive_record_id, created_by,
                title, description, category, status, visibility, version, last_activity_at, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, NOW(), NOW(), NOW())
            """,
            d.id(), d.organizationId(), d.collectionId(), d.archiveRecordId(), d.createdBy(),
            d.title(), d.description(), d.category().name(), d.status().name(), d.visibility()
        );
        return findDiscussionById(d.id()).orElse(d);
    }

    @Override
    public Optional<Discussion> findDiscussionById(UUID id) {
        return jdbcTemplate.query("SELECT * FROM community_discussions WHERE id = ?", discussionMapper(), id).stream().findFirst();
    }

    @Override
    public List<Discussion> listDiscussions(
        UUID viewerUserId,
        boolean isPlatformAdmin,
        UUID organizationId,
        UUID archiveRecordId,
        DiscussionCategory category,
        DiscussionStatus status,
        int page,
        int size
    ) {
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT d.* FROM community_discussions d WHERE d.status NOT IN ('HIDDEN', 'REMOVED') "
        );
        if (!isPlatformAdmin) {
            sql.append("""
                 AND (
                     d.visibility = 'PUBLIC'
                     OR (d.organization_id IS NOT NULL AND EXISTS (
                         SELECT 1 FROM organization_memberships om
                         WHERE om.organization_id = d.organization_id AND om.user_id = ? AND om.status = 'ACTIVE'
                     ))
                 )
                """);
            params.add(viewerUserId);
        }
        if (organizationId != null) {
            sql.append(" AND d.organization_id = ? ");
            params.add(organizationId);
        }
        if (archiveRecordId != null) {
            sql.append(" AND d.archive_record_id = ? ");
            params.add(archiveRecordId);
        }
        if (category != null) {
            sql.append(" AND d.category = ? ");
            params.add(category.name());
        }
        if (status != null) {
            sql.append(" AND d.status = ? ");
            params.add(status.name());
        }
        sql.append(" ORDER BY d.last_activity_at DESC LIMIT ? OFFSET ?");
        params.add(size);
        params.add(page * size);
        return jdbcTemplate.query(sql.toString(), discussionMapper(), params.toArray());
    }

    @Override
    public Discussion updateDiscussion(Discussion d) {
        int rows = jdbcTemplate.update(
            """
            UPDATE community_discussions
            SET title = ?, description = ?, category = ?, status = ?, visibility = ?,
                last_activity_at = ?, updated_at = NOW(), version = version + 1
            WHERE id = ? AND version = ?
            """,
            d.title(), d.description(), d.category().name(), d.status().name(), d.visibility(),
            java.sql.Timestamp.from(d.lastActivityAt()), d.id(), d.version()
        );
        if (rows == 0) {
            throw new CommunityConflictException("Concurrent modification conflict on discussion " + d.id());
        }
        return findDiscussionById(d.id()).orElse(d);
    }

    @Override
    public DiscussionComment addComment(DiscussionComment c) {
        jdbcTemplate.update(
            """
            INSERT INTO community_comments (
                id, discussion_id, parent_comment_id, created_by, content,
                mentioned_user_ids, helpful_count, depth, status, version, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb), ?, ?, ?, 0, NOW(), NOW())
            """,
            c.id(), c.discussionId(), c.parentCommentId(), c.createdBy(), c.content(),
            toJson(c.mentionedUserIds().stream().map(UUID::toString).toList()),
            c.helpfulCount(), c.depth(), c.status().name()
        );
        jdbcTemplate.update("UPDATE community_discussions SET last_activity_at = NOW(), updated_at = NOW() WHERE id = ?", c.discussionId());
        return findCommentById(c.id()).orElse(c);
    }

    @Override
    public Optional<DiscussionComment> findCommentById(UUID commentId) {
        return jdbcTemplate.query("SELECT * FROM community_comments WHERE id = ?", commentMapper(), commentId).stream().findFirst();
    }

    @Override
    public List<DiscussionComment> listCommentsByDiscussion(UUID discussionId, int page, int size) {
        return jdbcTemplate.query(
            """
            SELECT * FROM community_comments
            WHERE discussion_id = ? AND status NOT IN ('HIDDEN', 'REMOVED')
            ORDER BY created_at ASC LIMIT ? OFFSET ?
            """,
            commentMapper(),
            discussionId, size, page * size
        );
    }

    @Override
    public DiscussionComment updateComment(DiscussionComment c) {
        int rows = jdbcTemplate.update(
            "UPDATE community_comments SET content = ?, status = ?, updated_at = NOW(), version = version + 1 WHERE id = ? AND version = ?",
            c.content(), c.status().name(), c.id(), c.version()
        );
        if (rows == 0) {
            throw new CommunityConflictException("Concurrent modification conflict on comment " + c.id());
        }
        return findCommentById(c.id()).orElse(c);
    }

    @Override
    public void followDiscussion(UUID discussionId, UUID userId) {
        jdbcTemplate.update(
            "INSERT INTO discussion_followers (id, discussion_id, user_id, created_at) VALUES (?, ?, ?, NOW()) ON CONFLICT (discussion_id, user_id) DO NOTHING",
            UUID.randomUUID(), discussionId, userId
        );
    }

    @Override
    public void unfollowDiscussion(UUID discussionId, UUID userId) {
        jdbcTemplate.update("DELETE FROM discussion_followers WHERE discussion_id = ? AND user_id = ?", discussionId, userId);
    }

    @Override
    public List<UUID> findDiscussionFollowerIds(UUID discussionId) {
        return jdbcTemplate.queryForList("SELECT user_id FROM discussion_followers WHERE discussion_id = ?", UUID.class, discussionId);
    }

    @Override
    public Annotation createAnnotation(Annotation a) {
        jdbcTemplate.update(
            """
            INSERT INTO community_annotations (
                id, organization_id, archive_record_id, source_version, target_type,
                target_id, target_reference, created_by, content, edit_history,
                annotation_type, status, resolved_by, resolved_at, version, created_at, updated_at
            ) VALUES (
                ?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?, ?, CAST(? AS jsonb),
                ?, ?, ?, ?, 0, NOW(), NOW()
            )
            """,
            a.id(), a.organizationId(), a.archiveRecordId(), a.sourceVersion(), a.targetType().name(),
            a.targetId(), toJson(a.targetReference()), a.createdBy(), a.content(), toJson(a.editHistory()),
            a.annotationType().name(), a.status().name(), a.resolvedBy(),
            a.resolvedAt() != null ? java.sql.Timestamp.from(a.resolvedAt()) : null
        );
        return findAnnotationById(a.id()).orElse(a);
    }

    @Override
    public Optional<Annotation> findAnnotationById(UUID id) {
        return jdbcTemplate.query("SELECT * FROM community_annotations WHERE id = ?", annotationMapper(), id).stream().findFirst();
    }

    @Override
    public List<Annotation> listAnnotationsByRecord(UUID archiveRecordId, AnnotationStatus statusFilter, int page, int size) {
        if (statusFilter != null) {
            return jdbcTemplate.query(
                "SELECT * FROM community_annotations WHERE archive_record_id = ? AND status = ? ORDER BY created_at DESC LIMIT ? OFFSET ?",
                annotationMapper(), archiveRecordId, statusFilter.name(), size, page * size
            );
        }
        return jdbcTemplate.query(
            "SELECT * FROM community_annotations WHERE archive_record_id = ? ORDER BY created_at DESC LIMIT ? OFFSET ?",
            annotationMapper(), archiveRecordId, size, page * size
        );
    }

    @Override
    public Annotation updateAnnotation(Annotation a) {
        int rows = jdbcTemplate.update(
            """
            UPDATE community_annotations
            SET source_version = ?, content = ?, edit_history = CAST(? AS jsonb),
                status = ?, resolved_by = ?, resolved_at = ?, updated_at = NOW(), version = version + 1
            WHERE id = ? AND version = ?
            """,
            a.sourceVersion(), a.content(), toJson(a.editHistory()), a.status().name(),
            a.resolvedBy(), a.resolvedAt() != null ? java.sql.Timestamp.from(a.resolvedAt()) : null,
            a.id(), a.version()
        );
        if (rows == 0) {
            throw new CommunityConflictException("Concurrent modification conflict on annotation " + a.id());
        }
        return findAnnotationById(a.id()).orElse(a);
    }

    @Override
    public int markStaleAnnotationsForRecord(UUID archiveRecordId, int currentRecordVersion) {
        return jdbcTemplate.update(
            "UPDATE community_annotations SET status = 'STALE', updated_at = NOW() WHERE archive_record_id = ? AND source_version < ? AND status = 'OPEN'",
            archiveRecordId, currentRecordVersion
        );
    }

    @Override
    public KnowledgeContribution createContribution(KnowledgeContribution c) {
        jdbcTemplate.update(
            """
            INSERT INTO knowledge_contributions (
                id, organization_id, archive_record_id, contributor_id, contribution_type,
                title, proposed_content, supporting_references, base_record_version,
                applied_record_version, status, idempotency_key, version, submitted_at, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, CAST(? AS jsonb), CAST(? AS jsonb), ?, ?, ?, ?, 0, ?, NOW(), NOW())
            """,
            c.id(), c.organizationId(), c.archiveRecordId(), c.contributorId(), c.contributionType().name(),
            c.title(), toJson(c.proposedContent()), toJson(c.supportingReferences()),
            c.baseRecordVersion(), c.appliedRecordVersion(), c.status().name(), c.idempotencyKey(),
            c.submittedAt() != null ? java.sql.Timestamp.from(c.submittedAt()) : null
        );
        return findContributionById(c.id()).orElse(c);
    }

    @Override
    public Optional<KnowledgeContribution> findContributionById(UUID id) {
        return jdbcTemplate.query("SELECT * FROM knowledge_contributions WHERE id = ?", contributionMapper(), id).stream().findFirst();
    }

    @Override
    public Optional<KnowledgeContribution> findContributionByIdempotencyKey(UUID contributorId, String idempotencyKey) {
        return jdbcTemplate.query(
            "SELECT * FROM knowledge_contributions WHERE contributor_id = ? AND idempotency_key = ?",
            contributionMapper(), contributorId, idempotencyKey
        ).stream().findFirst();
    }

    @Override
    public List<KnowledgeContribution> listContributionsForUser(UUID contributorId, UUID organizationId, ContributionStatus status, int page, int size) {
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM knowledge_contributions WHERE (contributor_id = ? OR status <> 'DRAFT') ");
        params.add(contributorId);
        if (organizationId != null) {
            sql.append(" AND organization_id = ? ");
            params.add(organizationId);
        }
        if (status != null) {
            sql.append(" AND status = ? ");
            params.add(status.name());
        }
        sql.append(" ORDER BY updated_at DESC LIMIT ? OFFSET ?");
        params.add(size);
        params.add(page * size);
        return jdbcTemplate.query(sql.toString(), contributionMapper(), params.toArray());
    }

    @Override
    public List<KnowledgeContribution> listReviewQueue(UUID organizationId, ContributionStatus status, int page, int size) {
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM knowledge_contributions WHERE 1=1 ");
        if (organizationId != null) {
            sql.append(" AND organization_id = ? ");
            params.add(organizationId);
        }
        if (status != null) {
            sql.append(" AND status = ? ");
            params.add(status.name());
        } else {
            sql.append(" AND status IN ('SUBMITTED', 'UNDER_REVIEW', 'NEEDS_CLARIFICATION') ");
        }
        sql.append(" ORDER BY submitted_at ASC NULLS LAST, created_at ASC LIMIT ? OFFSET ?");
        params.add(size);
        params.add(page * size);
        return jdbcTemplate.query(sql.toString(), contributionMapper(), params.toArray());
    }

    @Override
    public KnowledgeContribution updateContribution(KnowledgeContribution c) {
        int rows = jdbcTemplate.update(
            """
            UPDATE knowledge_contributions
            SET title = ?, proposed_content = CAST(? AS jsonb), supporting_references = CAST(? AS jsonb),
                applied_record_version = ?, status = ?, submitted_at = ?, updated_at = NOW(), version = version + 1
            WHERE id = ? AND version = ?
            """,
            c.title(), toJson(c.proposedContent()), toJson(c.supportingReferences()),
            c.appliedRecordVersion(), c.status().name(),
            c.submittedAt() != null ? java.sql.Timestamp.from(c.submittedAt()) : null,
            c.id(), c.version()
        );
        if (rows == 0) {
            throw new CommunityConflictException("Concurrent modification conflict on contribution " + c.id());
        }
        return findContributionById(c.id()).orElse(c);
    }

    @Override
    public ContributionReview saveReview(ContributionReview r) {
        jdbcTemplate.update(
            "INSERT INTO contribution_reviews (id, contribution_id, reviewer_id, decision, review_comment, created_at) VALUES (?, ?, ?, ?, ?, NOW())",
            r.id(), r.contributionId(), r.reviewerId(), r.decision().name(), r.reviewComment()
        );
        return r;
    }

    @Override
    public List<ContributionReview> listReviewsForContribution(UUID contributionId) {
        return jdbcTemplate.query(
            "SELECT * FROM contribution_reviews WHERE contribution_id = ? ORDER BY created_at ASC",
            (rs, rn) -> new ContributionReview(
                rs.getObject("id", UUID.class),
                rs.getObject("contribution_id", UUID.class),
                rs.getObject("reviewer_id", UUID.class),
                ReviewDecision.valueOf(rs.getString("decision")),
                rs.getString("review_comment"),
                toInstant(rs, "created_at")
            ),
            contributionId
        );
    }

    @Override
    public void appendContributionHistory(ContributionHistoryEntry e) {
        jdbcTemplate.update(
            "INSERT INTO community_contribution_history (id, contribution_id, actor_user_id, from_status, to_status, summary, created_at) VALUES (?, ?, ?, ?, ?, ?, NOW())",
            e.id(), e.contributionId(), e.actorUserId(),
            e.fromStatus() != null ? e.fromStatus().name() : null,
            e.toStatus().name(), e.summary()
        );
    }

    @Override
    public List<ContributionHistoryEntry> listContributionHistory(UUID contributionId) {
        return jdbcTemplate.query(
            "SELECT * FROM community_contribution_history WHERE contribution_id = ? ORDER BY created_at ASC",
            (rs, rn) -> {
                String fromStr = rs.getString("from_status");
                return new ContributionHistoryEntry(
                    rs.getObject("id", UUID.class),
                    rs.getObject("contribution_id", UUID.class),
                    rs.getObject("actor_user_id", UUID.class),
                    fromStr == null ? null : ContributionStatus.valueOf(fromStr),
                    ContributionStatus.valueOf(rs.getString("to_status")),
                    rs.getString("summary"),
                    toInstant(rs, "created_at")
                );
            },
            contributionId
        );
    }

    @Override
    public ModerationReport createReport(ModerationReport r) {
        jdbcTemplate.update(
            """
            INSERT INTO community_reports (
                id, organization_id, reporter_id, target_type, target_id,
                report_reason, description, status, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW())
            """,
            r.id(), r.organizationId(), r.reporterId(), r.targetType().name(), r.targetId(),
            r.reason().name(), r.description(), r.status().name()
        );
        return findReportById(r.id()).orElse(r);
    }

    @Override
    public Optional<ModerationReport> findReportById(UUID id) {
        return jdbcTemplate.query("SELECT * FROM community_reports WHERE id = ?", reportMapper(), id).stream().findFirst();
    }

    @Override
    public List<ModerationReport> listReports(UUID organizationId, ReportStatus status, int page, int size) {
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM community_reports WHERE 1=1 ");
        if (organizationId != null) {
            sql.append(" AND organization_id = ? ");
            params.add(organizationId);
        }
        if (status != null) {
            sql.append(" AND status = ? ");
            params.add(status.name());
        }
        sql.append(" ORDER BY created_at DESC LIMIT ? OFFSET ?");
        params.add(size);
        params.add(page * size);
        return jdbcTemplate.query(sql.toString(), reportMapper(), params.toArray());
    }

    @Override
    public ModerationReport updateReportStatus(UUID reportId, ReportStatus status, UUID moderatorId) {
        jdbcTemplate.update(
            "UPDATE community_reports SET status = ?, assigned_moderator_id = ?, resolved_at = CASE WHEN ? IN ('RESOLVED','DISMISSED') THEN NOW() ELSE resolved_at END WHERE id = ?",
            status.name(), moderatorId, status.name(), reportId
        );
        return findReportById(reportId).orElseThrow(() -> new CommunityNotFoundException("Report not found: " + reportId));
    }

    @Override
    public ModerationAction saveModerationAction(ModerationAction a) {
        jdbcTemplate.update(
            "INSERT INTO community_moderation_actions (id, report_id, moderator_id, action, rationale, created_at) VALUES (?, ?, ?, ?, ?, NOW())",
            a.id(), a.reportId(), a.moderatorId(), a.action().name(), a.rationale()
        );
        return a;
    }

    @Override
    public void applyModerationContentState(ReportTargetType targetType, UUID targetId, ModerationActionType action) {
        if (action != ModerationActionType.HIDE_CONTENT && action != ModerationActionType.REMOVE_CONTENT) {
            return;
        }
        String newStatus = action == ModerationActionType.HIDE_CONTENT ? "HIDDEN" : "REMOVED";
        switch (targetType) {
            case DISCUSSION -> jdbcTemplate.update("UPDATE community_discussions SET status = ?, updated_at = NOW() WHERE id = ?", newStatus, targetId);
            case COMMENT -> jdbcTemplate.update("UPDATE community_comments SET status = ?, updated_at = NOW() WHERE id = ?", newStatus, targetId);
            case ANNOTATION -> jdbcTemplate.update("UPDATE community_annotations SET status = ?, updated_at = NOW() WHERE id = ?", newStatus, targetId);
            default -> {}
        }
    }

    @Override
    public CommunityNotification saveNotification(CommunityNotification n) {
        jdbcTemplate.update(
            """
            INSERT INTO community_notifications (id, user_id, notification_type, title, message, resource_type, resource_id, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, NOW())
            """,
            n.id(), n.userId(), n.notificationType(), n.title(), n.message(), n.resourceType(), n.resourceId()
        );
        return n;
    }

    @Override
    public List<CommunityNotification> listNotifications(UUID userId, boolean unreadOnly, int page, int size) {
        String sql = unreadOnly
            ? "SELECT * FROM community_notifications WHERE user_id = ? AND read_at IS NULL ORDER BY created_at DESC LIMIT ? OFFSET ?"
            : "SELECT * FROM community_notifications WHERE user_id = ? ORDER BY created_at DESC LIMIT ? OFFSET ?";
        return jdbcTemplate.query(sql, notificationMapper(), userId, size, page * size);
    }

    @Override
    public void markNotificationRead(UUID notificationId, UUID userId) {
        jdbcTemplate.update("UPDATE community_notifications SET read_at = NOW() WHERE id = ? AND user_id = ? AND read_at IS NULL", notificationId, userId);
    }

    @Override
    public void markAllNotificationsRead(UUID userId) {
        jdbcTemplate.update("UPDATE community_notifications SET read_at = NOW() WHERE user_id = ? AND read_at IS NULL", userId);
    }

    @Override
    public NotificationPreferences getNotificationPreferences(UUID userId) {
        return jdbcTemplate.query(
            "SELECT * FROM community_notification_preferences WHERE user_id = ?",
            (rs, rn) -> new NotificationPreferences(
                rs.getObject("user_id", UUID.class),
                rs.getBoolean("discussion_replies"),
                rs.getBoolean("mentions"),
                rs.getBoolean("contribution_updates"),
                rs.getBoolean("review_notifications"),
                rs.getBoolean("moderation_notifications"),
                toInstant(rs, "updated_at")
            ),
            userId
        ).stream().findFirst().orElseGet(() -> NotificationPreferences.defaults(userId));
    }

    @Override
    public NotificationPreferences saveNotificationPreferences(NotificationPreferences p) {
        jdbcTemplate.update(
            """
            INSERT INTO community_notification_preferences (
                user_id, discussion_replies, mentions, contribution_updates, review_notifications, moderation_notifications, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, NOW())
            ON CONFLICT (user_id) DO UPDATE SET
                discussion_replies = EXCLUDED.discussion_replies,
                mentions = EXCLUDED.mentions,
                contribution_updates = EXCLUDED.contribution_updates,
                review_notifications = EXCLUDED.review_notifications,
                moderation_notifications = EXCLUDED.moderation_notifications,
                updated_at = NOW()
            """,
            p.userId(), p.discussionReplies(), p.mentions(), p.contributionUpdates(),
            p.reviewNotifications(), p.moderationNotifications()
        );
        return getNotificationPreferences(p.userId());
    }

    private RowMapper<CommunityProfile> profileMapper() {
        return (rs, rn) -> new CommunityProfile(
            rs.getObject("id", UUID.class),
            rs.getObject("user_id", UUID.class),
            rs.getString("display_name"),
            rs.getString("bio"),
            rs.getString("avatar_url"),
            fromJsonList(rs.getString("languages")),
            fromJsonList(rs.getString("areas_of_interest")),
            fromJsonList(rs.getString("expertise_areas")),
            fromJsonList(rs.getString("cultural_knowledge_areas")),
            fromJsonList(rs.getString("public_affiliations")),
            CommunityProfile.Visibility.valueOf(rs.getString("profile_visibility")),
            null,
            toInstant(rs, "created_at"),
            toInstant(rs, "updated_at")
        );
    }

    private RowMapper<Discussion> discussionMapper() {
        return (rs, rn) -> new Discussion(
            rs.getObject("id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getObject("collection_id", UUID.class),
            rs.getObject("archive_record_id", UUID.class),
            rs.getObject("created_by", UUID.class),
            rs.getString("title"),
            rs.getString("description"),
            DiscussionCategory.valueOf(rs.getString("category")),
            DiscussionStatus.valueOf(rs.getString("status")),
            rs.getString("visibility"),
            rs.getLong("version"),
            toInstant(rs, "last_activity_at"),
            toInstant(rs, "created_at"),
            toInstant(rs, "updated_at")
        );
    }

    private RowMapper<DiscussionComment> commentMapper() {
        return (rs, rn) -> new DiscussionComment(
            rs.getObject("id", UUID.class),
            rs.getObject("discussion_id", UUID.class),
            rs.getObject("parent_comment_id", UUID.class),
            rs.getObject("created_by", UUID.class),
            rs.getString("content"),
            fromJsonList(rs.getString("mentioned_user_ids")).stream().map(UUID::fromString).toList(),
            rs.getInt("helpful_count"),
            rs.getInt("depth"),
            DiscussionComment.CommentStatus.valueOf(rs.getString("status")),
            rs.getLong("version"),
            toInstant(rs, "created_at"),
            toInstant(rs, "updated_at")
        );
    }

    private RowMapper<Annotation> annotationMapper() {
        return (rs, rn) -> new Annotation(
            rs.getObject("id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getObject("archive_record_id", UUID.class),
            rs.getInt("source_version"),
            AnnotationTargetType.valueOf(rs.getString("target_type")),
            rs.getObject("target_id", UUID.class),
            fromJsonMap(rs.getString("target_reference")),
            rs.getObject("created_by", UUID.class),
            rs.getString("content"),
            fromJsonListOfMaps(rs.getString("edit_history")),
            AnnotationType.valueOf(rs.getString("annotation_type")),
            AnnotationStatus.valueOf(rs.getString("status")),
            rs.getObject("resolved_by", UUID.class),
            toInstant(rs, "resolved_at"),
            rs.getLong("version"),
            toInstant(rs, "created_at"),
            toInstant(rs, "updated_at")
        );
    }

    private RowMapper<KnowledgeContribution> contributionMapper() {
        return (rs, rn) -> new KnowledgeContribution(
            rs.getObject("id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getObject("archive_record_id", UUID.class),
            rs.getObject("contributor_id", UUID.class),
            ContributionType.valueOf(rs.getString("contribution_type")),
            rs.getString("title"),
            fromJsonMap(rs.getString("proposed_content")),
            fromJsonListOfMaps(rs.getString("supporting_references")),
            rs.getInt("base_record_version"),
            rs.getObject("applied_record_version") != null ? rs.getInt("applied_record_version") : null,
            ContributionStatus.valueOf(rs.getString("status")),
            rs.getString("idempotency_key"),
            rs.getLong("version"),
            toInstant(rs, "submitted_at"),
            toInstant(rs, "created_at"),
            toInstant(rs, "updated_at")
        );
    }

    private RowMapper<ModerationReport> reportMapper() {
        return (rs, rn) -> new ModerationReport(
            rs.getObject("id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getObject("reporter_id", UUID.class),
            ReportTargetType.valueOf(rs.getString("target_type")),
            rs.getObject("target_id", UUID.class),
            ReportReason.valueOf(rs.getString("report_reason")),
            rs.getString("description"),
            ReportStatus.valueOf(rs.getString("status")),
            rs.getObject("assigned_moderator_id", UUID.class),
            toInstant(rs, "created_at"),
            toInstant(rs, "resolved_at")
        );
    }

    private RowMapper<CommunityNotification> notificationMapper() {
        return (rs, rn) -> new CommunityNotification(
            rs.getObject("id", UUID.class),
            rs.getObject("user_id", UUID.class),
            rs.getString("notification_type"),
            rs.getString("title"),
            rs.getString("message"),
            rs.getString("resource_type"),
            rs.getObject("resource_id", UUID.class),
            toInstant(rs, "read_at"),
            toInstant(rs, "created_at")
        );
    }

    private Instant toInstant(ResultSet rs, String col) throws SQLException {
        var ts = rs.getTimestamp(col);
        return ts == null ? null : ts.toInstant();
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }

    private List<String> fromJsonList(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private Map<String, Object> fromJsonMap(String raw) {
        if (raw == null || raw.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    private List<Map<String, Object>> fromJsonListOfMaps(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
