package com.echoarchive.search.api.dto;

import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.model.SearchMode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record SearchRequest(
    @Size(max = 500, message = "Query must not exceed 500 characters")
    String query,
    SearchMode mode,
    List<String> languageCodes,
    List<UUID> categoryIds,
    List<UUID> collectionIds,
    List<KnowledgeSourceType> sourceTypes,
    UUID organizationId,
    Boolean verifiedOnly,
    Boolean groupByRecord,
    @Min(0) Integer page,
    @Min(1) @Max(100) Integer size
) {}
