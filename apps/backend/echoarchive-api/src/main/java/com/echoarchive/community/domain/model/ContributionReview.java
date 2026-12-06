package com.echoarchive.community.domain.model;

import java.time.Instant;
import java.util.UUID;

public record ContributionReview(
    UUID id,
    UUID contributionId,
    UUID reviewerId,
    ReviewDecision decision,
    String reviewComment,
    Instant createdAt
) {}
