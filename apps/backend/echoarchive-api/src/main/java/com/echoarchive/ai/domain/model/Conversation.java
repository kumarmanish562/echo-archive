package com.echoarchive.ai.domain.model;

import java.time.Instant;
import java.util.UUID;

public record Conversation(
    UUID id,
    UUID userId,
    UUID organizationId,
    String title,
    ConversationStatus status,
    String preferredLanguage,
    Instant createdAt,
    Instant updatedAt
) {}
