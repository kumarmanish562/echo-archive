package com.echoarchive.search.domain.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Versioned search index descriptor. Tracks normalizer, chunker, and embedding model
 * compatibility so incompatible models are never mixed in vector queries.
 */
public record IndexVersion(
    UUID id,
    int versionNumber,
    String indexName,
    String normalizerVersion,
    String chunkerVersion,
    String embeddingProvider,
    String embeddingModel,
    String embeddingModelVersion,
    int embeddingDimension,
    IndexVersionStatus status,
    long documentCount,
    long chunkCount,
    Map<String, Object> validationReport,
    UUID createdBy,
    Instant createdAt,
    Instant validatedAt,
    Instant activatedAt,
    Instant retiredAt
) {
    public String modelSignature() {
        return embeddingProvider + ":" + embeddingModel + ":" + embeddingModelVersion + ":" + embeddingDimension;
    }
}
