package com.echoarchive.search.domain.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Persisted vector embedding coupled strictly to model, version, and dimension metadata.
 */
public record ChunkEmbedding(
    UUID id,
    UUID chunkId,
    UUID indexVersionId,
    String embeddingProvider,
    String embeddingModel,
    String embeddingModelVersion,
    int embeddingDimension,
    float[] vector,
    Map<String, Object> generationMetadata,
    Instant createdAt
) {}
