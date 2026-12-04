package com.echoarchive.search.api.dto;

import com.echoarchive.search.domain.model.*;

import java.util.List;
import java.util.UUID;

public record SearchResponse(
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
    List<GroupedResultDto> results
) {
    public static SearchResponse from(SearchResultPage p) {
        return new SearchResponse(
            p.query(),
            p.mode(),
            p.activeIndexVersionId(),
            p.activeIndexVersionNumber(),
            p.embeddingModel(),
            p.totalHits(),
            p.totalGroups(),
            p.page(),
            p.size(),
            p.latencyMs(),
            p.results().stream().map(GroupedResultDto::from).toList()
        );
    }

    public record GroupedResultDto(
        UUID groupId,
        UUID archiveRecordId,
        UUID collectionId,
        UUID organizationId,
        UUID categoryId,
        String title,
        String primaryLanguageCode,
        double topScore,
        int matchedChunkCount,
        ProvenanceSummary provenance,
        List<MatchedChunkDto> chunks
    ) {
        public static GroupedResultDto from(GroupedSearchResult g) {
            return new GroupedResultDto(
                g.groupId(),
                g.archiveRecordId(),
                g.collectionId(),
                g.organizationId(),
                g.categoryId(),
                g.title(),
                g.primaryLanguageCode(),
                g.topScore(),
                g.matchedChunkCount(),
                g.provenanceSummary(),
                g.chunks().stream().map(MatchedChunkDto::from).toList()
            );
        }
    }

    public record MatchedChunkDto(
        UUID chunkId,
        KnowledgeSourceType sourceType,
        UUID sourceId,
        int sourceVersion,
        ChunkType chunkType,
        String languageCode,
        String excerpt,
        String highlightedExcerpt,
        double score,
        Double keywordScore,
        Double semanticScore,
        Integer keywordRank,
        Integer semanticRank,
        List<String> matchedModes,
        SourceReference sourceReference,
        ProvenanceSummary provenance
    ) {
        public static MatchedChunkDto from(SearchHit h) {
            return new MatchedChunkDto(
                h.chunkId(),
                h.sourceType(),
                h.sourceId(),
                h.sourceVersion(),
                h.chunkType(),
                h.languageCode(),
                h.excerpt(),
                h.highlightedExcerpt(),
                h.score(),
                h.keywordScore(),
                h.semanticScore(),
                h.keywordRank(),
                h.semanticRank(),
                h.matchedModes(),
                h.sourceReference(),
                h.provenanceSummary()
            );
        }
    }
}
