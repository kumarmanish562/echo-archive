package com.echoarchive.processing.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for processing job
 */
public record ProcessingJobResponse(
    UUID jobId,
    UUID mediaAssetId,
    String processingType,
    String processorVersion,
    String status,
    int attemptCount,
    int maxAttempts,
    Instant startedAt,
    Instant completedAt,
    String errorCode,
    String errorMessage,
    Instant createdAt,
    Instant updatedAt
) {}
