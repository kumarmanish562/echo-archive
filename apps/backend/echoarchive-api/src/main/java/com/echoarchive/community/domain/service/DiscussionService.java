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

@Service
public class DiscussionService {

    private final CommunityRepository repository;
    private final CommunityAuthorizationPort authorizationPort;
    private final ArchiveIntegrationPort archivePort;
    private final CommunityNotificationService notificationService;
    private final CommunityEventPublisher eventPublisher;
    private final CommunityProperties properties;

    public DiscussionService(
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
    public Discussion createDiscussion(
        UUID userId,
        boolean platformAdmin,
        UUID organizationId,
        UUID collectionId,
        UUID archiveRecordId,
        String title,
        String description,
        DiscussionCategory category,
        String visibility
    ) {
        authorizationPort.assertUserActive(userId);
        if (title == null || title.isBlank() || title.trim().length() > properties.getMaxDiscussionTitleLength()) {
            throw new IllegalArgumentException("Discussion title must be 1.." + properties.getMaxDiscussionTitleLength() + " characters");
        }
        if (description == null || description.isBlank() || description.length() > properties.getMaxCommentLength()) {
            throw new IllegalArgumentException("Discussion description is invalid or too long");
        }

        UUID resolvedOrgId = organizationId;
        UUID resolvedColId = collectionId;
        String resolvedVisibility = (visibility == null || visibility.isBlank()) ? properties.getDefaultVisibility() : visibility.toUpperCase(Locale.ROOT);

        if (archiveRecordId != null) {
            authorizationPort.assertCanCreateInRecord(userId, archiveRecordId, "community.discussion.create", platformAdmin);
            var rec = archivePort.getRecordMetadata(archiveRecordId);
            resolvedOrgId = rec.organizationId();
            resolvedColId = rec.collectionId();
            if ("PUBLIC".equalsIgnoreCase(resolvedVisibility) && !"PUBLIC".equalsIgnoreCase(rec.visibility())) {
                resolvedVisibility = rec.visibility();
            }
        } else if (resolvedOrgId != null && !platformAdmin
            && !authorizationPort.hasOrganizationPermission(userId, resolvedOrgId, "community.discussion.create", false)) {
            throw new AccessDeniedException("User lacks community.discussion.create in organization " + resolvedOrgId);
        }

        Instant now = Instant.now();
        Discussion created = repository.createDiscussion(new Discussion(
            UUID.randomUUID(),
            resolvedOrgId,
            resolvedColId,
            archiveRecordId,
            userId,
            sanitizeText(title),
            sanitizeText(description),
            category != null ? category : DiscussionCategory.GENERAL_QUESTION,
            DiscussionStatus.OPEN,
            resolvedVisibility,
            0L,
            now,
            now,
            now
        ));

        repository.followDiscussion(created.id(), userId);
        eventPublisher.publishOutboxAndAudit(
            "echoarchive.community.discussion.created.v1",
            "COMMUNITY_DISCUSSION_CREATED",
            userId,
            resolvedOrgId,
            "DISCUSSION",
            created.id(),
            Map.of("category", created.category().name())
        );
        return created;
    }

    public List<Discussion> listDiscussions(
        UUID userId,
        boolean platformAdmin,
        UUID organizationId,
        UUID archiveRecordId,
        DiscussionCategory category,
        DiscussionStatus status,
        int page,
        int size
    ) {
        authorizationPort.assertUserActive(userId);
        if (organizationId != null && !platformAdmin && !authorizationPort.isMemberOfOrganization(userId, organizationId)) {
            throw new AccessDeniedException("User cannot access discussions for organization " + organizationId);
        }
        return repository.listDiscussions(userId, platformAdmin, organizationId, archiveRecordId, category, status,
            Math.max(0, page), Math.max(1, Math.min(size, 50)));
    }

    public Discussion getDiscussion(UUID discussionId, UUID userId, boolean platformAdmin) {
        authorizationPort.assertUserActive(userId);
        Discussion d = repository.findDiscussionById(discussionId)
            .orElseThrow(() -> new CommunityNotFoundException("Discussion not found: " + discussionId));
        assertCanViewDiscussion(d, userId, platformAdmin);
        return d;
    }

    @Transactional
    public Discussion updateDiscussion(UUID discussionId, UUID userId, boolean platformAdmin, String newTitle, String newDescription) {
        Discussion d = getDiscussion(discussionId, userId, platformAdmin);
        if (!d.createdBy().equals(userId) && !platformAdmin) {
            throw new AccessDeniedException("Only discussion creator can update this discussion");
        }
        Discussion updated = new Discussion(
            d.id(), d.organizationId(), d.collectionId(), d.archiveRecordId(), d.createdBy(),
            newTitle != null && !newTitle.isBlank() ? sanitizeText(newTitle) : d.title(),
            newDescription != null && !newDescription.isBlank() ? sanitizeText(newDescription) : d.description(),
            d.category(), d.status(), d.visibility(), d.version(), Instant.now(), d.createdAt(), Instant.now()
        );
        return repository.updateDiscussion(updated);
    }

    @Transactional
    public Discussion resolveDiscussion(UUID discussionId, UUID userId, boolean platformAdmin, DiscussionStatus targetStatus) {
        Discussion d = getDiscussion(discussionId, userId, platformAdmin);
        boolean canModerateOrManage = platformAdmin
            || (d.organizationId() != null && authorizationPort.hasOrganizationPermission(userId, d.organizationId(), "community.contribution.review", false));
        if (!d.createdBy().equals(userId) && !canModerateOrManage) {
            throw new AccessDeniedException("Not authorized to change discussion status");
        }
        DiscussionStatus next = targetStatus != null ? targetStatus : DiscussionStatus.RESOLVED;
        Discussion saved = repository.updateDiscussion(new Discussion(
            d.id(), d.organizationId(), d.collectionId(), d.archiveRecordId(), d.createdBy(),
            d.title(), d.description(), d.category(), next, d.visibility(), d.version(), Instant.now(), d.createdAt(), Instant.now()
        ));

        if (next == DiscussionStatus.RESOLVED) {
            repository.recordReputationEvent(d.createdBy(), d.organizationId(), "DISCUSSION_RESOLVED", 10, d.id());
            for (UUID followerId : repository.findDiscussionFollowerIds(d.id())) {
                if (!followerId.equals(userId)) {
                    notificationService.notifyUser(
                        followerId,
                        "ORGANIZATION".equalsIgnoreCase(d.visibility()) ? d.organizationId() : null,
                        "DISCUSSION_RESOLVED",
                        "Discussion resolved",
                        "Discussion \"" + d.title() + "\" has been marked resolved.",
                        "DISCUSSION",
                        d.id()
                    );
                }
            }
        }
        return saved;
    }

    @Transactional
    public DiscussionComment addComment(
        UUID discussionId,
        UUID userId,
        boolean platformAdmin,
        UUID parentCommentId,
        String content,
        List<UUID> mentionedUserIds
    ) {
        Discussion d = getDiscussion(discussionId, userId, platformAdmin);
        if (d.status() == DiscussionStatus.CLOSED || d.status() == DiscussionStatus.REMOVED || d.status() == DiscussionStatus.HIDDEN) {
            throw new IllegalStateException("Cannot comment on a closed or moderated discussion");
        }
        if (content == null || content.isBlank() || content.length() > properties.getMaxCommentLength()) {
            throw new IllegalArgumentException("Comment must be 1.." + properties.getMaxCommentLength() + " characters");
        }
        if (d.archiveRecordId() != null) {
            authorizationPort.assertCanCreateInRecord(userId, d.archiveRecordId(), "community.discussion.create", platformAdmin);
        } else if (d.organizationId() != null && !platformAdmin
            && !authorizationPort.hasOrganizationPermission(userId, d.organizationId(), "community.discussion.create", false)) {
            throw new AccessDeniedException("User lacks permission to comment in organization");
        }

        int depth = 0;
        UUID parentAuthorId = null;
        if (parentCommentId != null) {
            DiscussionComment parent = repository.findCommentById(parentCommentId)
                .orElseThrow(() -> new CommunityNotFoundException("Parent comment not found: " + parentCommentId));
            if (!parent.discussionId().equals(discussionId)) {
                throw new IllegalArgumentException("Parent comment does not belong to discussion");
            }
            depth = parent.depth() + 1;
            if (depth > properties.getMaxThreadDepth()) {
                throw new IllegalArgumentException("Maximum reply nesting depth (" + properties.getMaxThreadDepth() + ") exceeded");
            }
            parentAuthorId = parent.createdBy();
        }

        List<UUID> mentions = mentionedUserIds == null ? List.of() : mentionedUserIds.stream().distinct().limit(10).toList();
        Instant now = Instant.now();
        DiscussionComment comment = repository.addComment(new DiscussionComment(
            UUID.randomUUID(),
            discussionId,
            parentCommentId,
            userId,
            sanitizeText(content),
            mentions,
            0,
            depth,
            DiscussionComment.CommentStatus.ACTIVE,
            0L,
            now,
            now
        ));

        UUID orgScope = "PUBLIC".equalsIgnoreCase(d.visibility()) ? null : d.organizationId();
        Set<UUID> notified = new HashSet<>();
        for (UUID mId : mentions) {
            if (!mId.equals(userId) && notified.add(mId)) {
                notificationService.notifyUser(mId, orgScope, "USER_MENTION", "You were mentioned",
                    "Someone mentioned you in discussion \"" + d.title() + "\".", "DISCUSSION", d.id());
            }
        }
        if (parentAuthorId != null && !parentAuthorId.equals(userId) && notified.add(parentAuthorId)) {
            notificationService.notifyUser(parentAuthorId, orgScope, "DISCUSSION_REPLY", "New reply to your comment",
                "Someone replied to your comment in \"" + d.title() + "\".", "DISCUSSION", d.id());
        }
        if (!d.createdBy().equals(userId) && notified.add(d.createdBy())) {
            notificationService.notifyUser(d.createdBy(), orgScope, "DISCUSSION_REPLY", "New reply to discussion",
                "Someone replied to \"" + d.title() + "\".", "DISCUSSION", d.id());
        }

        eventPublisher.publishOutboxAndAudit(
            "echoarchive.community.comment.created.v1",
            "COMMUNITY_COMMENT_CREATED",
            userId,
            d.organizationId(),
            "COMMENT",
            comment.id(),
            Map.of("discussionId", discussionId.toString())
        );
        return comment;
    }

    public List<DiscussionComment> listComments(UUID discussionId, UUID userId, boolean platformAdmin, int page, int size) {
        getDiscussion(discussionId, userId, platformAdmin);
        return repository.listCommentsByDiscussion(discussionId, Math.max(0, page), Math.max(1, Math.min(size, 100)));
    }

    @Transactional
    public DiscussionComment editOwnComment(UUID commentId, UUID userId, String newContent) {
        authorizationPort.assertUserActive(userId);
        DiscussionComment existing = repository.findCommentById(commentId)
            .orElseThrow(() -> new CommunityNotFoundException("Comment not found: " + commentId));
        if (!existing.createdBy().equals(userId)) {
            throw new AccessDeniedException("User cannot edit another user's comment");
        }
        if (newContent == null || newContent.isBlank() || newContent.length() > properties.getMaxCommentLength()) {
            throw new IllegalArgumentException("Invalid comment content");
        }
        return repository.updateComment(new DiscussionComment(
            existing.id(), existing.discussionId(), existing.parentCommentId(), existing.createdBy(),
            sanitizeText(newContent), existing.mentionedUserIds(), existing.helpfulCount(), existing.depth(),
            DiscussionComment.CommentStatus.EDITED, existing.version(), existing.createdAt(), Instant.now()
        ));
    }

    @Transactional
    public void deleteOwnComment(UUID commentId, UUID userId, boolean platformAdmin) {
        authorizationPort.assertUserActive(userId);
        DiscussionComment existing = repository.findCommentById(commentId)
            .orElseThrow(() -> new CommunityNotFoundException("Comment not found: " + commentId));
        if (!existing.createdBy().equals(userId) && !platformAdmin) {
            throw new AccessDeniedException("User cannot delete another user's comment");
        }
        repository.updateComment(new DiscussionComment(
            existing.id(), existing.discussionId(), existing.parentCommentId(), existing.createdBy(),
            "[deleted by author]", List.of(), existing.helpfulCount(), existing.depth(),
            DiscussionComment.CommentStatus.DELETED, existing.version(), existing.createdAt(), Instant.now()
        ));
    }

    public void follow(UUID discussionId, UUID userId, boolean platformAdmin) {
        getDiscussion(discussionId, userId, platformAdmin);
        repository.followDiscussion(discussionId, userId);
    }

    public void unfollow(UUID discussionId, UUID userId) {
        authorizationPort.assertUserActive(userId);
        repository.unfollowDiscussion(discussionId, userId);
    }

    private void assertCanViewDiscussion(Discussion d, UUID userId, boolean platformAdmin) {
        if (d.status() == DiscussionStatus.REMOVED || d.status() == DiscussionStatus.HIDDEN) {
            if (!platformAdmin) {
                throw new CommunityNotFoundException("Discussion not available");
            }
        }
        if (d.archiveRecordId() != null) {
            authorizationPort.assertCanAccessArchiveRecord(userId, d.archiveRecordId(), platformAdmin);
        } else if (!"PUBLIC".equalsIgnoreCase(d.visibility()) && !platformAdmin) {
            if (d.organizationId() == null || !authorizationPort.isMemberOfOrganization(userId, d.organizationId())) {
                throw new AccessDeniedException("User cannot view private organization discussion");
            }
        }
    }

    private String sanitizeText(String raw) {
        return raw.replaceAll("<script[^>]*>.*?</script>", "").trim();
    }
}
