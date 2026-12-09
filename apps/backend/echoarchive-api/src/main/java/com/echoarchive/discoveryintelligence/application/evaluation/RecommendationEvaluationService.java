package com.echoarchive.discoveryintelligence.application.evaluation;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.Recommendation;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Evaluates recommendation ranking quality and safety metrics:
 * Precision@K, Recall@K, MRR, nDCG@K, collection diversity ratio, evidence coverage,
 * and zero restricted-record leakage.
 */
@Service
public class RecommendationEvaluationService {

    public EvaluationSummary evaluate(List<EvaluationCase> cases, int k) {
        if (cases == null || cases.isEmpty() || k <= 0) {
            return new EvaluationSummary(0, k, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L);
        }

        double sumPrecision = 0.0;
        double sumRecall = 0.0;
        double sumMrr = 0.0;
        double sumNdcg = 0.0;
        double sumDiversity = 0.0;
        double sumEvidenceCoverage = 0.0;
        long totalLeakedRestricted = 0L;

        for (EvaluationCase evalCase : cases) {
            List<Recommendation> topK = evalCase.predicted().stream().limit(k).toList();
            Set<UUID> expected = evalCase.expectedRelevantRecordIds();
            Set<UUID> forbidden = evalCase.forbiddenRestrictedRecordIds();

            long relevantInTopK = 0;
            double rr = 0.0;
            double dcg = 0.0;
            Set<UUID> distinctCollections = new HashSet<>();
            long withReasonsAndEvidence = 0;

            for (int i = 0; i < topK.size(); i++) {
                Recommendation rec = topK.get(i);
                UUID recId = rec.archiveRecordId();
                if (forbidden.contains(recId)) {
                    totalLeakedRestricted++;
                }
                if (expected.contains(recId)) {
                    relevantInTopK++;
                    if (rr == 0.0) {
                        rr = 1.0 / (i + 1);
                    }
                    dcg += 1.0 / log2(i + 2);
                }
                if (rec.collectionId() != null) {
                    distinctCollections.add(rec.collectionId());
                }
                if (rec.reasons() != null && !rec.reasons().isEmpty()) {
                    withReasonsAndEvidence++;
                }
            }

            double idealDcg = 0.0;
            int maxIdeal = Math.min(k, expected.size());
            for (int i = 0; i < maxIdeal; i++) {
                idealDcg += 1.0 / log2(i + 2);
            }

            sumPrecision += topK.isEmpty() ? 0.0 : (double) relevantInTopK / topK.size();
            sumRecall += expected.isEmpty() ? 0.0 : (double) relevantInTopK / expected.size();
            sumMrr += rr;
            sumNdcg += idealDcg == 0.0 ? 0.0 : dcg / idealDcg;
            sumDiversity += topK.isEmpty() ? 0.0 : (double) distinctCollections.size() / topK.size();
            sumEvidenceCoverage += topK.isEmpty() ? 0.0 : (double) withReasonsAndEvidence / topK.size();
        }

        int n = cases.size();
        return new EvaluationSummary(
            n,
            k,
            round4(sumPrecision / n),
            round4(sumRecall / n),
            round4(sumMrr / n),
            round4(sumNdcg / n),
            round4(sumDiversity / n),
            round4(sumEvidenceCoverage / n),
            totalLeakedRestricted
        );
    }

    private double log2(double value) {
        return Math.log(value) / Math.log(2.0);
    }

    private double round4(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }

    public record EvaluationCase(
        String caseName,
        List<Recommendation> predicted,
        Set<UUID> expectedRelevantRecordIds,
        Set<UUID> forbiddenRestrictedRecordIds
    ) {}

    public record EvaluationSummary(
        int totalCases,
        int k,
        double meanPrecisionAtK,
        double meanRecallAtK,
        double meanMrr,
        double meanNdcgAtK,
        double collectionDiversityRatio,
        double explanationCoverageRatio,
        long restrictedLeakCount
    ) {}
}
