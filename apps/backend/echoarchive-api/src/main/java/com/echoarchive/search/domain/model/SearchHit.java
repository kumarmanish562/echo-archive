package com.echoarchive.search.domain.model;

import java.util.List;
import java.util.UUID;

/**
 * Individual ranked chunk hit with score breakdown, highlighted excerpt, provenance, and source anchor.
 */
public record SearchHit(
    UUID chunkId,
    UUID indexVersionId,
    KnowledgeSourceType sourceType,
    UUID sourceId,
    int sourceVersion,
    UUID archiveRecordId,
    UUID collectionId,
    UUID organizationId,
    UUID categoryId,
    String languageCode,
    ChunkType chunkType,
    String title,
    String excerpt,
    String highlightedExcerpt,
    double score,
    Double keywordScore,
    Double semanticScore,
    Integer keywordRank,
    Integer semanticRank,
    List<String> matchedModes,
    SourceReference sourceReference,
    ProvenanceSummary provenanceSummary
) {}
