package com.echoarchive.ai.api.dto;

import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.model.SearchMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record AskQuestionRequest(
    @NotBlank(message = "Question must not be blank")
    @Size(max = 2000, message = "Question exceeds maximum request bounds")
    String question,
    UUID conversationId,
    @Size(max = 20)
    String responseLanguage,
    SearchMode retrievalMode,
    QuestionFilters filters,
    @Size(max = 255)
    String idempotencyKey
) {
    public record QuestionFilters(
        List<String> languages,
        List<UUID> categoryIds,
        List<UUID> collectionIds,
        List<UUID> historicalPeriodIds,
        List<KnowledgeSourceType> sourceTypes,
        UUID organizationId,
        Boolean verifiedOnly
    ) {}
}
