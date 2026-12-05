package com.echoarchive.ai.domain.model;

import java.time.Instant;
import java.util.UUID;

public record AiFeedback(
    UUID id,
    UUID messageId,
    UUID userId,
    Rating rating,
    String reason,
    String comment,
    Instant createdAt
) {
    public enum Rating {
        HELPFUL,
        PARTIAL,
        NOT_HELPFUL
    }
}
