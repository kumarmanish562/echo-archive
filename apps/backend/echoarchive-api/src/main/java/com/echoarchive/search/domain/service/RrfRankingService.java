package com.echoarchive.search.domain.service;

import com.echoarchive.search.domain.model.GroupedSearchResult;
import com.echoarchive.search.domain.model.SearchHit;
import com.echoarchive.search.domain.model.SearchMode;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Implements Reciprocal Rank Fusion (RRF), duplicate chunk suppression,
 * and grouping by parent archive record or source entity.
 */
@Service
public class RrfRankingService {

    public static final int DEFAULT_RRF_K = 60;

    public List<SearchHit> fuse(
        List<RankedCandidate> keywordCandidates,
        List<RankedCandidate> semanticCandidates,
        SearchMode mode,
        int rrfK
    ) {
        int k = rrfK > 0 ? rrfK : DEFAULT_RRF_K;
        Map<UUID, FusionAccumulator> fused = new LinkedHashMap<>();

        if (mode == SearchMode.KEYWORD || mode == SearchMode.HYBRID) {
            for (int i = 0; i < keywordCandidates.size(); i++) {
                RankedCandidate c = keywordCandidates.get(i);
                int rank = i + 1;
                FusionAccumulator acc = fused.computeIfAbsent(c.hit().chunkId(), id -> new FusionAccumulator(c.hit()));
                acc.keywordRank = rank;
                acc.keywordScore = c.rawScore();
                acc.rrfScore += 1.0 / (k + rank);
                acc.modes.add("KEYWORD");
            }
        }

        if (mode == SearchMode.SEMANTIC || mode == SearchMode.HYBRID) {
            for (int i = 0; i < semanticCandidates.size(); i++) {
                RankedCandidate c = semanticCandidates.get(i);
                int rank = i + 1;
                FusionAccumulator acc = fused.computeIfAbsent(c.hit().chunkId(), id -> new FusionAccumulator(c.hit()));
                acc.semanticRank = rank;
                acc.semanticScore = c.rawScore();
                acc.rrfScore += 1.0 / (k + rank);
                acc.modes.add("SEMANTIC");
            }
        }

        List<SearchHit> ranked = fused.values().stream()
            .sorted(Comparator
                .comparingDouble((FusionAccumulator a) -> a.rrfScore).reversed()
                .thenComparing(a -> a.base.chunkId()))
            .map(FusionAccumulator::toHit)
            .toList();

        return suppressNearDuplicates(ranked);
    }

    /**
     * Suppresses duplicate or near-identical normalized excerpts across overlapping chunks
     * of the same archive record while keeping the highest-ranked hit.
     */
    public List<SearchHit> suppressNearDuplicates(List<SearchHit> hits) {
        List<SearchHit> deduplicated = new ArrayList<>();
        Set<String> seenKeys = new HashSet<>();
        for (SearchHit hit : hits) {
            UUID recordKey = hit.archiveRecordId() != null ? hit.archiveRecordId() : hit.sourceId();
            String fingerprint = recordKey + "::" + canonicalFingerprint(hit.excerpt());
            if (seenKeys.add(fingerprint)) {
                deduplicated.add(hit);
            }
        }
        return deduplicated;
    }

    public List<GroupedSearchResult> groupByRecord(List<SearchHit> hits, int maxChunksPerGroup) {
        int limit = maxChunksPerGroup <= 0 ? 3 : maxChunksPerGroup;
        Map<UUID, List<SearchHit>> grouped = new LinkedHashMap<>();
        for (SearchHit hit : hits) {
            UUID groupId = hit.archiveRecordId() != null ? hit.archiveRecordId() : hit.sourceId();
            grouped.computeIfAbsent(groupId, id -> new ArrayList<>()).add(hit);
        }

        List<GroupedSearchResult> results = new ArrayList<>(grouped.size());
        for (Map.Entry<UUID, List<SearchHit>> entry : grouped.entrySet()) {
            List<SearchHit> groupHits = entry.getValue();
            SearchHit top = groupHits.get(0);
            List<SearchHit> limited = groupHits.size() > limit ? groupHits.subList(0, limit) : groupHits;
            results.add(new GroupedSearchResult(
                entry.getKey(),
                top.archiveRecordId(),
                top.collectionId(),
                top.organizationId(),
                top.categoryId(),
                top.title(),
                top.languageCode(),
                top.score(),
                groupHits.size(),
                top.provenanceSummary(),
                List.copyOf(limited)
            ));
        }
        return results;
    }

    private String canonicalFingerprint(String excerpt) {
        if (excerpt == null) {
            return "";
        }
        return excerpt.toLowerCase(Locale.ROOT)
            .replaceAll("[\\s\\p{Punct}]+", " ")
            .trim();
    }

    public record RankedCandidate(SearchHit hit, double rawScore) {}

    private static final class FusionAccumulator {
        private final SearchHit base;
        private double rrfScore = 0.0;
        private Double keywordScore;
        private Double semanticScore;
        private Integer keywordRank;
        private Integer semanticRank;
        private final Set<String> modes = new LinkedHashSet<>();

        private FusionAccumulator(SearchHit base) {
            this.base = base;
        }

        private SearchHit toHit() {
            return new SearchHit(
                base.chunkId(),
                base.indexVersionId(),
                base.sourceType(),
                base.sourceId(),
                base.sourceVersion(),
                base.archiveRecordId(),
                base.collectionId(),
                base.organizationId(),
                base.categoryId(),
                base.languageCode(),
                base.chunkType(),
                base.title(),
                base.excerpt(),
                base.highlightedExcerpt(),
                rrfScore,
                keywordScore,
                semanticScore,
                keywordRank,
                semanticRank,
                List.copyOf(modes),
                base.sourceReference(),
                base.provenanceSummary()
            );
        }
    }
}
