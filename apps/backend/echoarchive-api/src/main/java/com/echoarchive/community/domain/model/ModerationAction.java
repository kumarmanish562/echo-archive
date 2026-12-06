package com.echoarchive.community.domain.model;

import java.time.Instant;
import java.util.UUID;

public record ModerationAction(
    UUID id,
    UUID reportId,
    UUID moderatorId,
    ModerationActionType action,
    String rationale,
    Instant createdAt
) {}
