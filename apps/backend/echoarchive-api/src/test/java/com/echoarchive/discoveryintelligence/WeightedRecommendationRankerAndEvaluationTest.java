package com.echoarchive.discoveryintelligence;

import com.echoarchive.discoveryintelligence.application.evaluation.RecommendationEvaluationService;
import com.echoarchive.discoveryintelligence.application.evaluation.RecommendationEvaluationService.EvaluationCase;
import com.echoarchive.discoveryintelligence.application.recommendation.StructuredRecommendationExplainer;
import com.echoarchive.discoveryintelligence.application.recommendation.WeightedRecommendationRanker;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.RecommendationCategory;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WeightedRecommendationRankerAndEvaluationTest {

    private final WeightedRecommendationRanker ranker = new WeightedRecommendationRanker();
    private final StructuredRecommendationExplainer explainer = new StructuredRecommendationExplainer();
    private final RecommendationEvaluationService evaluationService = new RecommendationEvaluationService();

    @Test
    void mergesDuplicateCandidatesAndEnforcesCollectionDiversityCap() {
        UUID colA = UUID.randomUUID();
        UUID colB = UUID.randomUUID();
        UUID rec1 = UUID.randomUUID();
        UUID rec2 = UUID.randomUUID();
        UUID rec3 = UUID.randomUUID();
        UUID rec4 = UUID.randomUUID();

        RankingWeights weights = new RankingWeights("test-v1", 0.4, 0.3, 0.1, 0.1, 0.05, 0.05, 1, true);

        List<RecommendationCandidate> candidates = List.of(
            candidate(rec1, colA, "Harvest Song Part 1", "hne", "Chhattisgarhi", 0.90, 0.0, 0.8),
            // Duplicate signal for rec1 adding relationship evidence
            candidate(rec1, colA, "Harvest Song Part 1", "hne", "Chhattisgarhi", 0.40, 0.95, 0.8),
            candidate(rec2, colA, "Harvest Song Part 2", "hi", null, 0.88, 0.80, 0.7),
            candidate(rec3, colB, "Bastar Drum Tradition", "hne", "Halbi", 0.82, 0.75, 0.9),
            candidate(rec4, UUID.randomUUID(), "Surguja Folk Dance", "hi", "Surgujia", 0.70, 0.60, 0.5)
        );

        List<RecommendationCandidate> ranked = ranker.rank(candidates, weights, 3);
        assertEquals(3, ranked.size());
        // Merged signals keep max scores per dimension
        assertEquals(rec1, ranked.get(0).record().archiveRecordId());
        assertEquals(0.95, ranked.get(0).relationshipScore(), 0.001);
        // Because maxSameCollection=1, colB and distinct collections precede colA's second record
        assertEquals(colB, ranked.get(1).record().collectionId());
        assertNotEquals(colA, ranked.get(2).record().collectionId());
    }

    @Test
    void explainsRecommendationsWithoutFlatteningDialectsAndEvaluatesQuality() {
        UUID rel1 = UUID.randomUUID();
        UUID rel2 = UUID.randomUUID();
        UUID restricted = UUID.randomUUID();

        RankingWeights weights = new RankingWeights("eval-v1", 0.35, 0.25, 0.15, 0.10, 0.08, 0.07, 3, true);

        Recommendation r1 = explainer.explain(
            UUID.randomUUID(),
            candidate(rel1, UUID.randomUUID(), "Chera Harvest Oral History", "hne", "Chhattisgarhi", 0.92, 0.85, 0.90),
            weights, RecommendationCategory.CROSS_LANGUAGE, true
        );
        Recommendation r2 = explainer.explain(
            UUID.randomUUID(),
            candidate(rel2, UUID.randomUUID(), "Danda Folk Instrument Notes", "hi", "Surgujia", 0.78, 0.40, 0.80),
            weights, RecommendationCategory.CROSS_LANGUAGE, true
        );

        assertEquals("hne", r1.originalLanguage());
        assertEquals("Chhattisgarhi", r1.dialect());
        assertFalse(r1.reasons().isEmpty());
        assertTrue(r1.uncertaintyNote().contains("dialect"));

        var summary = evaluationService.evaluate(List.of(
            new EvaluationCase("harvest-cross-language", List.of(r1, r2), Set.of(rel1, rel2), Set.of(restricted))
        ), 2);

        assertEquals(1.0, summary.meanPrecisionAtK(), 0.0001);
        assertEquals(1.0, summary.meanRecallAtK(), 0.0001);
        assertEquals(1.0, summary.meanMrr(), 0.0001);
        assertEquals(1.0, summary.meanNdcgAtK(), 0.0001);
        assertEquals(1.0, summary.explanationCoverageRatio(), 0.0001);
        assertEquals(0L, summary.restrictedLeakCount());
    }

    private RecommendationCandidate candidate(
        UUID id, UUID colId, String title, String lang, String dialect,
        double semantic, double rel, double geo
    ) {
        ArchiveCandidateMetadata meta = new ArchiveCandidateMetadata(
            id, colId, UUID.randomUUID(), UUID.randomUUID(), "Folk Tradition",
            title, "Documented regional heritage", lang, "Devanagari", dialect,
            List.of("en"), "APPROVED", "Chhattisgarh", UUID.randomUUID(), "Modern Era",
            "PUBLIC", "PUBLISHED", true, Instant.now()
        );
        EvidenceRef ref = new EvidenceRef(id, "ARCHIVE_METADATA", "metadata:" + id, null, null, null);
        return new RecommendationCandidate(
            meta, semantic, rel, 0.8, 0.7, 0.6, geo,
            "KNOWLEDGE_CHUNK", "bge-m3", "v1",
            List.of(
                new CandidateSignal("SEMANTIC_SIMILARITY", semantic, "Shared seasonal harvest vocabulary.", List.of(ref)),
                new CandidateSignal("SAME_REGION", geo, "Documented in Chhattisgarh.", List.of(ref))
            ),
            List.of(ref)
        );
    }
}
