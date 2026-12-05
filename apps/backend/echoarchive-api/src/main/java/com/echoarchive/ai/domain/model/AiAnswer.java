package com.echoarchive.ai.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record AiAnswer(
    UUID messageId,
    UUID conversationId,
    UUID questionMessageId,
    MessageRole role,
    String answer,
    String responseLanguage,
    AnswerStatus answerStatus,
    boolean translatedAnswer,
    List<Claim> claims,
    List<Citation> citations,
    List<Evidence> evidenceSnapshots,
    List<String> limitations,
    List<String> followUpSuggestions,
    String modelProvider,
    String modelName,
    String promptVersion,
    Map<String, Object> tokenUsage,
    AnswerAssessment assessment,
    String correlationId,
    Instant createdAt
) {}
