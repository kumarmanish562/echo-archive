package com.echoarchive.search.domain.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Source knowledge document before chunking, retaining full provenance and eligibility status.
 */
public record KnowledgeDocument(
    UUID id,
    UUID indexVersionId,
    KnowledgeSourceType sourceType,
    UUID sourceId,
    int sourceVersion,
    UUID archiveRecordId,
    UUID collectionId,
    UUID organizationId,
    UUID categoryId,
    String languageCode,
    String title,
    String normalizedTitle,
    String rawContent,
    String normalizedContent,
    String contentHash,
    String normalizerVersion,
    String visibility,
    String sourceStatus,
    EligibilityStatus eligibilityStatus,
    ProvenanceSummary provenanceSummary,
    Map<String, Object> metadata,
    Instant createdAt,
    Instant updatedAt
) {
    public enum EligibilityStatus {
        ELIGIBLE,
        EXCLUDED_POLICY,
        EXCLUDED_VISIBILITY,
        EXCLUDED_STATUS,
        EXCLUDED_CULTURAL_RIGHTS
    }
}
