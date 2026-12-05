package com.echoarchive.ai.domain.port;

import java.util.List;
import java.util.Map;

public record LlmResponse(
    String rawJson,
    String answer,
    String responseLanguage,
    String answerStatus,
    List<GeneratedClaim> claims,
    List<GeneratedCitation> citations,
    List<String> limitations,
    List<String> followUpSuggestions,
    Map<String, Object> tokenUsage,
    long latencyMs
) {
    public record GeneratedClaim(
        String claimId,
        String text,
        List<String> evidenceIds,
        String confidence,
        Map<String, String> evidenceRelationships
    ) {}

    public record GeneratedCitation(
        String citationId,
        String evidenceId,
        String recordId,
        String chunkId,
        Map<String, Object> sourceReference
    ) {}
}
