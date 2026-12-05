package com.echoarchive.ai.api.dto;

import com.echoarchive.ai.domain.model.*;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.model.SourceReference;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record AiAnswerResponse(
    UUID messageId,
    UUID conversationId,
    UUID questionMessageId,
    MessageRole role,
    String answer,
    String responseLanguage,
    AnswerStatus answerStatus,
    boolean translatedAnswer,
    List<ClaimDto> claims,
    List<CitationDto> citations,
    List<String> limitations,
    List<String> followUpSuggestions,
    String modelProvider,
    String modelName,
    String promptVersion,
    Map<String, Object> tokenUsage,
    AnswerAssessment assessment,
    String correlationId,
    Instant createdAt
) {
    public static AiAnswerResponse from(AiAnswer a) {
        return new AiAnswerResponse(
            a.messageId(),
            a.conversationId(),
            a.questionMessageId(),
            a.role(),
            a.answer(),
            a.responseLanguage(),
            a.answerStatus(),
            a.translatedAnswer(),
            a.claims().stream().map(c -> new ClaimDto(
                c.id(), c.claimKey(), c.text(), c.groundingStatus(), c.citationIds(), c.confidence()
            )).toList(),
            a.citations().stream().map(cit -> new CitationDto(
                cit.id(), cit.citationKey(), cit.recordId(), cit.chunkId(),
                cit.sourceType(), cit.sourceId(), cit.sourceVersion(),
                cit.title(), cit.languageCode(), cit.sourceReference(), cit.translatedSource()
            )).toList(),
            a.limitations(),
            a.followUpSuggestions(),
            a.modelProvider(),
            a.modelName(),
            a.promptVersion(),
            a.tokenUsage(),
            a.assessment(),
            a.correlationId(),
            a.createdAt()
        );
    }

    public record ClaimDto(
        UUID id,
        String claimId,
        String text,
        Claim.GroundingStatus groundingStatus,
        List<String> citationIds,
        Double confidence
    ) {}

    public record CitationDto(
        UUID id,
        String citationId,
        UUID recordId,
        UUID chunkId,
        KnowledgeSourceType sourceType,
        UUID sourceId,
        int sourceVersion,
        String title,
        String languageCode,
        SourceReference sourceReference,
        boolean translatedSource
    ) {}
}
