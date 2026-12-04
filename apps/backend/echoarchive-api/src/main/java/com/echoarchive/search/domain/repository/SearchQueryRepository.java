package com.echoarchive.search.domain.repository;

import com.echoarchive.search.domain.model.*;
import com.echoarchive.search.domain.service.RrfRankingService.RankedCandidate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Backend retrieval port enforcing live authorization, index version isolation,
 * and embedding model/dimension matching in PostgreSQL.
 */
public interface SearchQueryRepository {

    List<RankedCandidate> searchKeyword(
        SearchQuery query,
        IndexVersion activeIndex,
        UUID userId,
        boolean isPlatformAdmin,
        int candidateLimit
    );

    List<RankedCandidate> searchSemantic(
        SearchQuery query,
        float[] queryVector,
        IndexVersion activeIndex,
        UUID userId,
        boolean isPlatformAdmin,
        int candidateLimit
    );

    Optional<KnowledgeChunk> findChunkById(UUID chunkId);

    List<KnowledgeChunk> findChunksBySource(KnowledgeSourceType sourceType, UUID sourceId, UUID indexVersionId);

    boolean isChunkAuthorizedForUser(UUID chunkId, UUID userId, boolean isPlatformAdmin);

    boolean isSourceAuthorizedForUser(KnowledgeSourceType sourceType, UUID sourceId, UUID userId, boolean isPlatformAdmin);

    void recordSearchAudit(
        UUID userId,
        UUID organizationId,
        String queryText,
        SearchMode mode,
        String languageFilter,
        int resultCount,
        long latencyMs,
        UUID indexVersionId
    );
}
