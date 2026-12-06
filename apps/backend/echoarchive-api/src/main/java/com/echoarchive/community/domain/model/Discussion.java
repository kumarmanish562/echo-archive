package com.echoarchive.community.domain.model;

import java.time.Instant;
import java.util.UUID;

public record Discussion(
    UUID id,
    UUID organizationId,
    UUID collectionId,
    UUID archiveRecordId,
    UUID createdBy,
    String title,
    String description,
    DiscussionCategory category,
    DiscussionStatus status,
    String visibility,
    long version,
    Instant lastActivityAt,
    Instant createdAt,
    Instant updatedAt
) {}
