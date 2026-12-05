package com.echoarchive.ai.domain.model;

import java.time.Instant;
import java.util.UUID;

public record GenerationEvent(
    UUID id,
    UUID conversationId,
    UUID messageId,
    UUID userId,
    UUID organizationId,
    String provider,
    String modelName,
    String promptVersion,
    long retrievalDurationMs,
    long generationDurationMs,
    long validationDurationMs,
    int inputTokens,
    int outputTokens,
    int evidenceCount,
    String status,
    String errorCode,
    String correlationId,
    Instant createdAt
) {}
