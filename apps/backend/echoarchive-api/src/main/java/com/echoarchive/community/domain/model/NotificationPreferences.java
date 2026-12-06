package com.echoarchive.community.domain.model;

import java.time.Instant;
import java.util.UUID;

public record NotificationPreferences(
    UUID userId,
    boolean discussionReplies,
    boolean mentions,
    boolean contributionUpdates,
    boolean reviewNotifications,
    boolean moderationNotifications,
    Instant updatedAt
) {
    public static NotificationPreferences defaults(UUID userId) {
        return new NotificationPreferences(userId, true, true, true, true, true, Instant.now());
    }
}
