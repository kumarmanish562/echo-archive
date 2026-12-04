package com.echoarchive.search.api.dto;

import com.echoarchive.search.domain.model.ChunkType;
import com.echoarchive.search.domain.model.KnowledgeChunk;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.model.ProvenanceSummary;
import com.echoarchive.search.domain.model.SourceReference;

import java.util.UUID;

public record ChunkDetailResponse(
    UUID chunkId,
    UUID indexVersionId,
    KnowledgeSourceType sourceType,
    UUID sourceId,
    int sourceVersion,
    ChunkType chunkType,
    String languageCode,
    String title,
    String originalExcerpt,
    SourceReference sourceReference,
    ProvenanceSummary provenance
) {
    public static ChunkDetailResponse from(KnowledgeChunk c) {
        return new ChunkDetailResponse(
            c.id(),
            c.indexVersionId(),
            c.sourceType(),
            c.sourceId(),
            c.sourceVersion(),
            c.chunkType(),
            c.languageCode(),
            c.title(),
            c.originalExcerpt(),
            c.toSourceReference(),
            c.provenanceSummary()
        );
    }
}
