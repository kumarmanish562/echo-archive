package com.echoarchive.discoveryintelligence.application.recommendation;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import com.echoarchive.discoveryintelligence.domain.port.RecommendationRanker;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Deterministic, explainable multi-signal ranker applying configurable weights:
 * score = w_s*S + w_r*R + w_l*L + w_t*T + w_c*C + w_g*G
 * with deduplication by record and per-collection diversity capping.
 */
@Component
public class WeightedRecommendationRanker implements RecommendationRanker {

    @Override
    public List<RecommendationCandidate> rank(
        List<RecommendationCandidate> candidates,
        RankingWeights weights,
        int limit
    ) {
        if (candidates == null || candidates.isEmpty() || limit <= 0) {
            return List.of();
        }

        // 1. Merge signals across providers for the same archive record
        Map<UUID, RecommendationCandidate> merged = new LinkedHashMap<>();
        for (RecommendationCandidate c : candidates) {
            if (c == null || c.record() == null || c.record().archiveRecordId() == null) {
                continue;
            }
            UUID recordId = c.record().archiveRecordId();
            merged.merge(recordId, c, this::mergeCandidates);
        }

        // 2. Compute deterministic score and sort stably (score DESC, title ASC, recordId ASC)
        record Scored(RecommendationCandidate candidate, double score) {}

        List<Scored> scoredList = merged.values().stream()
            .map(c -> new Scored(c, computeWeightedScore(c, weights)))
            .sorted(Comparator
                .comparingDouble(Scored::score).reversed()
                .thenComparing(s -> Optional.ofNullable(s.candidate().record().title()).orElse(""))
                .thenComparing(s -> s.candidate().record().archiveRecordId().toString()))
            .toList();

        // 3. Enforce per-collection diversity cap
        int maxPerCollection = Math.max(1, weights.maxSameCollection());
        Map<UUID, Integer> collectionCounts = new HashMap<>();
        List<RecommendationCandidate> selected = new ArrayList<>();
        List<RecommendationCandidate> overflow = new ArrayList<>();

        for (Scored s : scoredList) {
            UUID collectionId = s.candidate().record().collectionId();
            int count = collectionId == null ? 0 : collectionCounts.getOrDefault(collectionId, 0);
            if (collectionId == null || count < maxPerCollection) {
                selected.add(s.candidate());
                if (collectionId != null) {
                    collectionCounts.put(collectionId, count + 1);
                }
                if (selected.size() >= limit) {
                    break;
                }
            } else {
                overflow.add(s.candidate());
            }
        }

        // Fill remaining slots only if fewer than limit unique collections matched
        if (selected.size() < limit && !overflow.isEmpty()) {
            for (RecommendationCandidate extra : overflow) {
                if (selected.size() >= limit) {
                    break;
                }
                selected.add(extra);
            }
        }
        return selected;
    }

    public static double computeWeightedScore(RecommendationCandidate c, RankingWeights w) {
        double raw =
            w.semanticWeight() * clamp01(c.semanticScore()) +
            w.relationshipWeight() * clamp01(c.relationshipScore()) +
            w.languageWeight() * clamp01(c.languageScore()) +
            w.periodWeight() * clamp01(c.periodScore()) +
            w.categoryWeight() * clamp01(c.categoryScore()) +
            w.geographicWeight() * clamp01(c.geographicScore());
        double sumWeights = w.semanticWeight() + w.relationshipWeight() + w.languageWeight()
            + w.periodWeight() + w.categoryWeight() + w.geographicWeight();
        if (sumWeights <= 0.0) {
            return 0.0;
        }
        return Math.round((raw / sumWeights) * 10000.0) / 10000.0;
    }

    private RecommendationCandidate mergeCandidates(RecommendationCandidate a, RecommendationCandidate b) {
        List<CandidateSignal> combinedSignals = new ArrayList<>(a.signals());
        combinedSignals.addAll(b.signals());

        Map<String, EvidenceRef> dedupEvidence = new LinkedHashMap<>();
        for (EvidenceRef ref : a.evidence()) {
            dedupEvidence.putIfAbsent(evidenceKey(ref), ref);
        }
        for (EvidenceRef ref : b.evidence()) {
            dedupEvidence.putIfAbsent(evidenceKey(ref), ref);
        }

        return new RecommendationCandidate(
            a.record(),
            Math.max(a.semanticScore(), b.semanticScore()),
            Math.max(a.relationshipScore(), b.relationshipScore()),
            Math.max(a.languageScore(), b.languageScore()),
            Math.max(a.periodScore(), b.periodScore()),
            Math.max(a.categoryScore(), b.categoryScore()),
            Math.max(a.geographicScore(), b.geographicScore()),
            a.matchedSourceType() != null ? a.matchedSourceType() : b.matchedSourceType(),
            a.embeddingModel() != null ? a.embeddingModel() : b.embeddingModel(),
            a.embeddingModelVersion() != null ? a.embeddingModelVersion() : b.embeddingModelVersion(),
            combinedSignals,
            List.copyOf(dedupEvidence.values())
        );
    }

    private String evidenceKey(EvidenceRef ref) {
        return ref.sourceRecordId() + "|" + ref.sourceType() + "|" + ref.sourceReference() + "|" + ref.knowledgeChunkId();
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }
}
