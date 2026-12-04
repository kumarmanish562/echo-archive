package com.echoarchive.search.domain.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Source-aware semantic chunk ready for full-text and pgvector indexing.
 */
public record KnowledgeChunk(
    UUID id,
    UUID indexVersionId,
    UUID documentId,
    KnowledgeSourceType sourceType,
    UUID sourceId,
    int sourceVersion,
    UUID archiveRecordId,
    UUID collectionId,
    UUID organizationId,
    UUID categoryId,
    String languageCode,
    int chunkIndex,
    ChunkType chunkType,
    String title,
    String originalExcerpt,
    String normalizedText,
    String chunkHash,
    int tokenEstimate,
    Integer pageNumber,
    Long startTimeMs,
    Long endTimeMs,
    UUID segmentId,
    Integer paragraphIndex,
    String speakerLabel,
    UUID claimId,
    UUID termId,
    ProvenanceSummary provenanceSummary,
    Map<String, Object> metadata,
    Instant createdAt
) {
    public SourceReference toSourceReference() {
        return new SourceReference(
            sourceType,
            sourceId,
            sourceVersion,
            archiveRecordId,
            collectionId,
            organizationId,
            languageCode,
            pageNumber,
            startTimeMs,
            endTimeMs,
            segmentId,
            paragraphIndex,
            speakerLabel,
            claimId,
            termId,
            SourceReference.buildAnchor(sourceType, pageNumber, startTimeMs, paragraphIndex, segmentId)
        );
    }
}
