package com.echoarchive.community.domain.service;

import com.echoarchive.community.config.CommunityProperties;
import com.echoarchive.community.domain.model.CommunityNotification;
import com.echoarchive.community.domain.model.NotificationPreferences;
import com.echoarchive.community.domain.port.CommunityAuthorizationPort;
import com.echoarchive.community.domain.port.CommunityRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class CommunityNotificationService {

    private final CommunityRepository repository;
    private final CommunityAuthorizationPort authorizationPort;
    private final CommunityProperties properties;

    public CommunityNotificationService(
        CommunityRepository repository,
        CommunityAuthorizationPort authorizationPort,
        CommunityProperties properties
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.properties = properties;
    }

    public void notifyUser(
        UUID recipientUserId,
        UUID organizationScopeId,
        String notificationType,
        String title,
        String message,
        String resourceType,
        UUID resourceId
    ) {
        if (!properties.isNotificationEnabled() || recipientUserId == null) {
            return;
        }
        // Prevent cross-organization unauthorized notification delivery
        if (organizationScopeId != null && !authorizationPort.isMemberOfOrganization(recipientUserId, organizationScopeId)) {
            return;
        }
        NotificationPreferences prefs = repository.getNotificationPreferences(recipientUserId);
        if (!isCategoryEnabled(notificationType, prefs)) {
            return;
        }
        repository.saveNotification(new CommunityNotification(
            UUID.randomUUID(),
            recipientUserId,
            notificationType,
            title,
            message,
            resourceType,
            resourceId,
            null,
            Instant.now()
        ));
    }

    public List<CommunityNotification> listMyNotifications(UUID userId, boolean unreadOnly, int page, int size) {
        authorizationPort.assertUserActive(userId);
        return repository.listNotifications(userId, unreadOnly, Math.max(0, page), Math.max(1, Math.min(size, 50)));
    }

    public void markRead(UUID notificationId, UUID userId) {
        authorizationPort.assertUserActive(userId);
        repository.markNotificationRead(notificationId, userId);
    }

    public void markAllRead(UUID userId) {
        authorizationPort.assertUserActive(userId);
        repository.markAllNotificationsRead(userId);
    }

    public NotificationPreferences getPreferences(UUID userId) {
        authorizationPort.assertUserActive(userId);
        return repository.getNotificationPreferences(userId);
    }

    public NotificationPreferences updatePreferences(UUID userId, NotificationPreferences prefs) {
        authorizationPort.assertUserActive(userId);
        return repository.saveNotificationPreferences(new NotificationPreferences(
            userId,
            prefs.discussionReplies(),
            prefs.mentions(),
            prefs.contributionUpdates(),
            prefs.reviewNotifications(),
            prefs.moderationNotifications(),
            Instant.now()
        ));
    }

    private boolean isCategoryEnabled(String type, NotificationPreferences p) {
        if (type == null) return true;
        return switch (type) {
            case "DISCUSSION_REPLY", "DISCUSSION_RESOLVED" -> p.discussionReplies();
            case "USER_MENTION", "ANNOTATION_COMMENT" -> p.mentions();
            case "CONTRIBUTION_SUBMITTED", "CONTRIBUTION_NEEDS_CLARIFICATION", "CONTRIBUTION_APPROVED", "CONTRIBUTION_REJECTED" -> p.contributionUpdates();
            case "REVIEW_ASSIGNED" -> p.reviewNotifications();
            case "MODERATION_ACTION" -> p.moderationNotifications();
            default -> true;
        };
    }
}
