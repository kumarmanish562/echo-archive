package com.echoarchive.community.domain.model;

import java.time.Instant;
import java.util.UUID;

public record CommunityNotification(
    UUID id,
    UUID userId,
    String notificationType,
    String title,
    String message,
    String resourceType,
    UUID resourceId,
    Instant readAt,
    Instant createdAt
) {}
