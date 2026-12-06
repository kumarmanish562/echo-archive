package com.echoarchive.community.domain.model;

import java.time.Instant;
import java.util.UUID;

public record ContributionHistoryEntry(
    UUID id,
    UUID contributionId,
    UUID actorUserId,
    ContributionStatus fromStatus,
    ContributionStatus toStatus,
    String summary,
    Instant createdAt
) {}
