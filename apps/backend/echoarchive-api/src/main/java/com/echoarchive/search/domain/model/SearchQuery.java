package com.echoarchive.search.domain.model;

import java.util.List;
import java.util.UUID;

/**
 * Validated search query object. Default mode is HYBRID.
 */
public record SearchQuery(
    String query,
    SearchMode mode,
    List<String> languageCodes,
    List<UUID> categoryIds,
    List<UUID> collectionIds,
    List<KnowledgeSourceType> sourceTypes,
    UUID organizationId,
    boolean verifiedOnly,
    boolean groupByRecord,
    int page,
    int size
) {
    public SearchQuery {
        mode = mode == null ? SearchMode.HYBRID : mode;
        languageCodes = languageCodes == null ? List.of() : List.copyOf(languageCodes);
        categoryIds = categoryIds == null ? List.of() : List.copyOf(categoryIds);
        collectionIds = collectionIds == null ? List.of() : List.copyOf(collectionIds);
        sourceTypes = sourceTypes == null ? List.of() : List.copyOf(sourceTypes);
        page = Math.max(0, page);
        size = size <= 0 ? 20 : Math.min(size, 100);
    }
}
