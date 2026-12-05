package com.echoarchive.ai.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record Message(
    UUID id,
    UUID conversationId,
    UUID parentMessageId,
    MessageRole role,
    String content,
    String languageCode,
    AnswerStatus answerStatus,
    String modelProvider,
    String modelName,
    String promptVersion,
    Map<String, Object> tokenUsage,
    String idempotencyKey,
    List<String> limitations,
    List<String> followUpSuggestions,
    boolean translatedAnswer,
    String correlationId,
    Instant createdAt
) {}
