package com.echoarchive.community.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record KnowledgeContribution(
    UUID id,
    UUID organizationId,
    UUID archiveRecordId,
    UUID contributorId,
    ContributionType contributionType,
    String title,
    Map<String, Object> proposedContent,
    List<Map<String, Object>> supportingReferences,
    int baseRecordVersion,
    Integer appliedRecordVersion,
    ContributionStatus status,
    String idempotencyKey,
    long version,
    Instant submittedAt,
    Instant createdAt,
    Instant updatedAt
) {}
