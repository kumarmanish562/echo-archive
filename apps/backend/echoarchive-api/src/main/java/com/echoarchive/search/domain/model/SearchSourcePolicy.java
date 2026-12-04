package com.echoarchive.search.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Cultural rights and AI indexing eligibility policy for a specific source.
 */
public record SearchSourcePolicy(
    UUID id,
    KnowledgeSourceType sourceType,
    UUID sourceId,
    UUID organizationId,
    UUID archiveRecordId,
    UUID collectionId,
    boolean aiIndexingAllowed,
    boolean publicSearchAllowed,
    CulturalSensitivity culturalSensitivity,
    String restrictionReason,
    UUID updatedBy,
    Instant createdAt,
    Instant updatedAt
) {
    public enum CulturalSensitivity {
        STANDARD,
        COMMUNITY_ONLY,
        SACRED_RESTRICTED,
        CONFIDENTIAL
    }
}
