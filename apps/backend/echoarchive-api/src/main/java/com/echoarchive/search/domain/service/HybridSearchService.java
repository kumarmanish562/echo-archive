package com.echoarchive.search.domain.service;

import com.echoarchive.search.domain.model.*;
import com.echoarchive.search.domain.port.EmbeddingProvider;
import com.echoarchive.search.domain.repository.SearchIndexRepository;
import com.echoarchive.search.domain.repository.SearchQueryRepository;
import com.echoarchive.search.domain.service.RrfRankingService.RankedCandidate;
import com.echoarchive.search.infrastructure.embedding.EmbeddingProviderRegistry;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Primary semantic search orchestrator.
 * Defaults to HYBRID search combining PostgreSQL FTS/trigram keyword search and pgvector
 * cosine similarity via Reciprocal Rank Fusion (RRF), strictly enforcing backend authorization
 * and embedding model compatibility.
 */
@Service
public class HybridSearchService {

    private static final int CANDIDATE_MULTIPLIER = 4;
    private static final int MIN_CANDIDATE_POOL = 40;

    private final SearchIndexRepository indexRepository;
    private final SearchQueryRepository queryRepository;
    private final EmbeddingProviderRegistry providerRegistry;
    private final RrfRankingService rrfRankingService;
    private final SearchAuthorizationService authorizationService;

    public HybridSearchService(
        SearchIndexRepository indexRepository,
        SearchQueryRepository queryRepository,
        EmbeddingProviderRegistry providerRegistry,
        RrfRankingService rrfRankingService,
        SearchAuthorizationService authorizationService
    ) {
        this.indexRepository = indexRepository;
        this.queryRepository = queryRepository;
        this.providerRegistry = providerRegistry;
        this.rrfRankingService = rrfRankingService;
        this.authorizationService = authorizationService;
    }

    public SearchResultPage search(SearchQuery query, UUID userId, boolean isPlatformAdmin) {
        long startNs = System.nanoTime();
        authorizationService.assertUserActive(userId);

        Optional<IndexVersion> activeOpt = indexRepository.findActiveIndexVersion();
        if (activeOpt.isEmpty()) {
            return new SearchResultPage(
                query.query(), query.mode(), null, null, null,
                0L, 0L, query.page(), query.size(), 0L, List.of()
            );
        }

        IndexVersion activeIndex = activeOpt.get();
        int candidateLimit = Math.max(MIN_CANDIDATE_POOL, (query.page() + 1) * query.size() * CANDIDATE_MULTIPLIER);

        List<RankedCandidate> keywordCandidates = Collections.emptyList();
        List<RankedCandidate> semanticCandidates = Collections.emptyList();

        if (query.mode() == SearchMode.KEYWORD || query.mode() == SearchMode.HYBRID) {
            keywordCandidates = queryRepository.searchKeyword(query, activeIndex, userId, isPlatformAdmin, candidateLimit);
        }

        if ((query.mode() == SearchMode.SEMANTIC || query.mode() == SearchMode.HYBRID)
            && query.query() != null && !query.query().isBlank()) {
            EmbeddingProvider provider = providerRegistry.requireCompatibleForIndex(activeIndex);
            String queryLang = query.languageCodes().size() == 1 ? query.languageCodes().get(0) : "en";
            if (!provider.supportsLanguage(queryLang)) {
                throw new IllegalArgumentException("Unsupported query language '" + queryLang + "' for embedding model " + provider.modelName());
            }
            float[] queryVector = provider.embed(query.query(), queryLang);
            semanticCandidates = queryRepository.searchSemantic(query, queryVector, activeIndex, userId, isPlatformAdmin, candidateLimit);
        }

        List<SearchHit> fusedHits = rrfRankingService.fuse(keywordCandidates, semanticCandidates, query.mode(), RrfRankingService.DEFAULT_RRF_K);

        List<GroupedSearchResult> allGroups = query.groupByRecord()
            ? rrfRankingService.groupByRecord(fusedHits, 3)
            : fusedHits.stream()
                .map(h -> new GroupedSearchResult(
                    h.chunkId(), h.archiveRecordId(), h.collectionId(), h.organizationId(), h.categoryId(),
                    h.title(), h.languageCode(), h.score(), 1, h.provenanceSummary(), List.of(h)
                ))
                .toList();

        int fromIndex = Math.min(query.page() * query.size(), allGroups.size());
        int toIndex = Math.min(fromIndex + query.size(), allGroups.size());
        List<GroupedSearchResult> pagedGroups = allGroups.subList(fromIndex, toIndex);

        long latencyMs = (System.nanoTime() - startNs) / 1_000_000L;
        queryRepository.recordSearchAudit(
            userId,
            query.organizationId(),
            query.query(),
            query.mode(),
            String.join(",", query.languageCodes()),
            fusedHits.size(),
            latencyMs,
            activeIndex.id()
        );

        return new SearchResultPage(
            query.query(),
            query.mode(),
            activeIndex.id(),
            activeIndex.versionNumber(),
            activeIndex.embeddingModel(),
            fusedHits.size(),
            allGroups.size(),
            query.page(),
            query.size(),
            latencyMs,
            pagedGroups
        );
    }
}
