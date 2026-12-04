package com.echoarchive.search.domain.model;

import java.util.List;
import java.util.UUID;

/**
 * Grouped search result aggregated by archiveRecordId (or sourceId when record-less),
 * containing deduplicated matched chunks sorted by fused relevance score.
 */
public record GroupedSearchResult(
    UUID groupId,
    UUID archiveRecordId,
    UUID collectionId,
    UUID organizationId,
    UUID categoryId,
    String title,
    String primaryLanguageCode,
    double topScore,
    int matchedChunkCount,
    ProvenanceSummary provenanceSummary,
    List<SearchHit> chunks
) {}
