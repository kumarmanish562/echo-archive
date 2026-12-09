package com.echoarchive.discoveryintelligence.application.recommendation;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.RecommendationCategory;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import com.echoarchive.discoveryintelligence.domain.port.RecommendationExplainer;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Produces transparent, evidence-backed structured explanations for every recommendation.
 * Never fabricates cultural claims; explicitly notes uncertainty when only metadata matches exist.
 */
@Component
public class StructuredRecommendationExplainer implements RecommendationExplainer {

    @Override
    public Recommendation explain(
        UUID itemId,
        RecommendationCandidate candidate,
        RankingWeights weights,
        RecommendationCategory requestedCategory,
        boolean crossLanguage
    ) {
        ArchiveCandidateMetadata rec = candidate.record();
        double score = WeightedRecommendationRanker.computeWeightedScore(candidate, weights);

        // Deduplicate reasons by type while preserving weight contribution context
        Map<String, RecommendationReason> reasonsByType = new LinkedHashMap<>();
        double totalWeight = Math.max(0.0001,
            weights.semanticWeight() + weights.relationshipWeight() + weights.languageWeight()
                + weights.periodWeight() + weights.categoryWeight() + weights.geographicWeight());

        for (CandidateSignal sig : candidate.signals()) {
            double contribution = switch (sig.signalType()) {
                case "SEMANTIC_SIMILARITY", "KEYWORD_MATCH" ->
                    (weights.semanticWeight() * sig.score()) / totalWeight;
                case "APPROVED_RELATIONSHIP" ->
                    (weights.relationshipWeight() * sig.score()) / totalWeight;
                case "LANGUAGE_COMPATIBILITY" ->
                    (weights.languageWeight() * sig.score()) / totalWeight;
                case "SAME_HISTORICAL_PERIOD" ->
                    (weights.periodWeight() * sig.score()) / totalWeight;
                case "SAME_CULTURAL_CATEGORY" ->
                    (weights.categoryWeight() * sig.score()) / totalWeight;
                case "SAME_REGION" ->
                    (weights.geographicWeight() * sig.score()) / totalWeight;
                default -> 0.0;
            };
            reasonsByType.putIfAbsent(
                sig.signalType(),
                new RecommendationReason(
                    sig.signalType(),
                    sig.description(),
                    Math.round(contribution * 10000.0) / 10000.0
                )
            );
        }

        List<RecommendationReason> reasons = new ArrayList<>(reasonsByType.values());
        if (reasons.isEmpty()) {
            reasons.add(new RecommendationReason(
                "PUBLIC_ARCHIVE_DISCOVERY",
                "Published heritage record matching current exploration filters.",
                0.0
            ));
        }

        List<EvidenceRef> evidence = candidate.evidence() != null ? candidate.evidence() : List.of();
        String uncertaintyNote = buildUncertaintyNote(candidate, crossLanguage, evidence);
        String summary = reasons.stream()
            .map(RecommendationReason::description)
            .collect(Collectors.joining(" "));

        return new Recommendation(
            itemId,
            rec.archiveRecordId(),
            rec.collectionId(),
            rec.organizationId(),
            rec.title(),
            rec.originalLanguage(),
            rec.originalScript(),
            rec.dialect(),
            rec.translationLanguages() != null ? rec.translationLanguages() : List.of(),
            rec.translationStatus(),
            rec.region(),
            rec.historicalPeriodName(),
            resolveCategory(candidate, requestedCategory, crossLanguage),
            score,
            uncertaintyNote,
            reasons,
            evidence,
            summary
        );
    }

    private RecommendationCategory resolveCategory(
        RecommendationCandidate candidate,
        RecommendationCategory requestedCategory,
        boolean crossLanguage
    ) {
        if (crossLanguage) {
            return RecommendationCategory.CROSS_LANGUAGE;
        }
        if (requestedCategory != null) {
            return requestedCategory;
        }
        if (candidate.relationshipScore() > 0) {
            return RecommendationCategory.RELATED_RECORDS;
        }
        if (candidate.geographicScore() > 0) {
            return RecommendationCategory.SAME_REGION;
        }
        if (candidate.periodScore() > 0) {
            return RecommendationCategory.SAME_HISTORICAL_PERIOD;
        }
        if (candidate.languageScore() > 0) {
            return RecommendationCategory.SAME_LANGUAGE;
        }
        if (candidate.categoryScore() > 0) {
            return RecommendationCategory.SAME_CULTURAL_CATEGORY;
        }
        return RecommendationCategory.PERSONALIZED;
    }

    private String buildUncertaintyNote(
        RecommendationCandidate candidate,
        boolean crossLanguage,
        List<EvidenceRef> evidence
    ) {
        boolean hasVerifiedRelationship = candidate.relationshipScore() > 0;
        boolean hasPassageMatch = candidate.semanticScore() > 0.15;
        if (crossLanguage) {
            return "Cross-language discovery preserves original language and dialect metadata; translations should be reviewed alongside primary sources.";
        }
        if (!hasVerifiedRelationship && !hasPassageMatch) {
            return "Suggested from shared catalog metadata rather than verified historical lineage.";
        }
        if (evidence.isEmpty()) {
            return "Candidate matched index signals; review underlying archive record directly for provenance context.";
        }
        return "Explanation reflects authorized archive metadata and indexed source evidence.";
    }
}
