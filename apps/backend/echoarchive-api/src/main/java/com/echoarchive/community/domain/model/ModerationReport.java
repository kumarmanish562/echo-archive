package com.echoarchive.community.domain.model;

import java.time.Instant;
import java.util.UUID;

public record ModerationReport(
    UUID id,
    UUID organizationId,
    UUID reporterId,
    ReportTargetType targetType,
    UUID targetId,
    ReportReason reason,
    String description,
    ReportStatus status,
    UUID assignedModeratorId,
    Instant createdAt,
    Instant resolvedAt
) {}
