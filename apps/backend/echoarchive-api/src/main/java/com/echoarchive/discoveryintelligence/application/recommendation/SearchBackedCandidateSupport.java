package com.echoarchive.discoveryintelligence.application.recommendation;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceRepository;
import com.echoarchive.search.domain.model.*;
import com.echoarchive.search.domain.service.HybridSearchService;

import java.util.*;

/**
 * Shared support bridging SearchService (keyword & semantic pgvector retrieval)
 * into RecommendationCandidate records without duplicating search normalization or scoring logic.
 */
final class SearchBackedCandidateSupport {

    private final HybridSearchService hybridSearchService;
    private final DiscoveryIntelligenceRepository repository;

    SearchBackedCandidateSupport(
        HybridSearchService hybridSearchService,
        DiscoveryIntelligenceRepository repository
    ) {
        this.hybridSearchService = hybridSearchService;
        this.repository = repository;
    }

    List<RecommendationCandidate> fetchSearchCandidates(
        RecommendationRequest request,
        DiscoveryProfile profile,
        SearchMode mode,
        boolean semanticSignal
    ) {
        if (request.userId() == null) {
            return List.of();
        }
        String queryText = resolveQueryText(request, profile);
        if (queryText == null || queryText.isBlank()) {
            return List.of();
        }

        List<String> langFilter = request.crossLanguage()
            ? List.of()
            : (request.preferredLanguages() != null && !request.preferredLanguages().isEmpty()
                ? request.preferredLanguages()
                : (profile != null && profile.personalizationEnabled() ? profile.preferredLanguages() : List.of()));

        int fetchSize = Math.min(30, Math.max(10, request.limit() * 2));
        SearchQuery searchQuery = new SearchQuery(
            queryText,
            mode,
            langFilter != null ? langFilter : List.of(),
            request.categoryIds() != null ? request.categoryIds() : List.of(),
            List.of(),
            List.of(),
            request.organizationId(),
            false,
            true,
            0,
            fetchSize
        );

        SearchResultPage page;
        try {
            page = hybridSearchService.search(searchQuery, request.userId(), request.platformAdmin());
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return List.of();
        }
        if (page == null || page.results() == null || page.results().isEmpty()) {
            return List.of();
        }

        List<UUID> recordIds = page.results().stream()
            .map(GroupedSearchResult::archiveRecordId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        Map<UUID, ArchiveCandidateMetadata> metadataById = repository.findArchiveRecordMetadataByIds(recordIds);

        List<RecommendationCandidate> out = new ArrayList<>();
        for (GroupedSearchResult group : page.results()) {
            if (group.archiveRecordId() == null || group.archiveRecordId().equals(request.contextRecordId())) {
                continue;
            }
            ArchiveCandidateMetadata meta = metadataById.get(group.archiveRecordId());
            if (meta == null) {
                continue;
            }
            double normalizedScore = normalizeSearchScore(group.topScore());
            List<EvidenceRef> refs = extractEvidenceRefs(group);
            String signalType = semanticSignal ? "SEMANTIC_SIMILARITY" : "KEYWORD_MATCH";
            String desc = semanticSignal
                ? "Shares semantic and thematic similarity in indexed heritage passages."
                : "Matches key cultural terminology and historical expressions.";
            CandidateSignal signal = new CandidateSignal(signalType, normalizedScore, desc, refs);

            out.add(new RecommendationCandidate(
                meta,
                semanticSignal ? normalizedScore : normalizedScore * 0.45,
                0.0,
                0.0,
                0.0,
                0.0,
                0.0,
                refs.isEmpty() ? null : refs.get(0).sourceType(),
                page.embeddingModel(),
                null,
                List.of(signal),
                refs
            ));
        }
        return out;
    }

    private String resolveQueryText(RecommendationRequest request, DiscoveryProfile profile) {
        if (request.queryText() != null && !request.queryText().isBlank()) {
            return request.queryText().trim();
        }
        if (request.contextRecordId() != null) {
            var metaOpt = repository.findArchiveRecordMetadata(request.contextRecordId());
            if (metaOpt.isPresent()) {
                ArchiveCandidateMetadata meta = metaOpt.get();
                return (meta.title() + " " + Optional.ofNullable(meta.region()).orElse("")).trim();
            }
        }
        if (profile != null && profile.personalizationEnabled() && !profile.interests().isEmpty()) {
            return String.join(" ", profile.interests());
        }
        return null;
    }

    private List<EvidenceRef> extractEvidenceRefs(GroupedSearchResult group) {
        if (group.chunks() == null) {
            return List.of();
        }
        return group.chunks().stream()
            .limit(2)
            .map(hit -> new EvidenceRef(
                hit.archiveRecordId(),
                hit.sourceType() != null ? hit.sourceType().name() : "KNOWLEDGE_CHUNK",
                hit.sourceReference() != null && hit.sourceReference().deepLinkAnchor() != null
                    ? hit.sourceReference().deepLinkAnchor()
                    : (hit.sourceId() != null ? hit.sourceId().toString() : "chunk"),
                null,
                hit.chunkId(),
                hit.excerpt()
            ))
            .toList();
    }

    private double normalizeSearchScore(double score) {
        if (score <= 0) {
            return 0.0;
        }
        // RRF scores typically fall around 0.01 - 0.05; clamp normalized score smoothly into (0, 1]
        if (score <= 0.1) {
            return Math.min(1.0, score * 15.0);
        }
        return Math.min(1.0, score);
    }
}
