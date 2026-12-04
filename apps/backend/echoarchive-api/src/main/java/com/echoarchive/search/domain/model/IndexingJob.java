package com.echoarchive.search.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Persistent indexing job with idempotency key and retry tracking.
 */
public record IndexingJob(
    UUID id,
    String idempotencyKey,
    UUID indexVersionId,
    IndexingJobType jobType,
    KnowledgeSourceType sourceType,
    UUID sourceId,
    UUID organizationId,
    IndexingJobStatus status,
    int attemptCount,
    int maxAttempts,
    Instant nextRetryAt,
    int totalDocuments,
    int processedDocuments,
    int skippedDocuments,
    int failedDocuments,
    String errorMessage,
    UUID requestedBy,
    Instant startedAt,
    Instant completedAt,
    Instant createdAt,
    Instant updatedAt
) {}
