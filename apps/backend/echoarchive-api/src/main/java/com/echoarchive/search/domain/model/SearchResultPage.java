package com.echoarchive.search.domain.model;

import java.util.List;
import java.util.UUID;

/**
 * Paginated search response with execution metadata.
 */
public record SearchResultPage(
    String query,
    SearchMode mode,
    UUID activeIndexVersionId,
    Integer activeIndexVersionNumber,
    String embeddingModel,
    long totalHits,
    long totalGroups,
    int page,
    int size,
    long latencyMs,
    List<GroupedSearchResult> results
) {}
