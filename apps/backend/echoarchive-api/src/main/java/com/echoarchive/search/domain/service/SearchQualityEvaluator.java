package com.echoarchive.search.domain.service;

import com.echoarchive.search.domain.model.GroupedSearchResult;
import com.echoarchive.search.domain.model.SearchMode;
import com.echoarchive.search.domain.model.SearchQuery;
import com.echoarchive.search.domain.model.SearchResultPage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Evaluates search retrieval quality across KEYWORD, SEMANTIC, and HYBRID modes
 * using Precision@K, Recall@K, MRR, and NDCG@K.
 */
@Service
public class SearchQualityEvaluator {

    private final HybridSearchService searchService;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public SearchQualityEvaluator(
        HybridSearchService searchService,
        JdbcTemplate jdbcTemplate,
        ObjectMapper objectMapper
    ) {
        this.searchService = searchService;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public EvaluationSummary evaluate(
        List<LabeledQuery> benchmark,
        SearchMode mode,
        int k,
        UUID userId,
        boolean isPlatformAdmin,
        UUID indexVersionId,
        String datasetVersion,
        boolean persistResult
    ) {
        if (benchmark == null || benchmark.isEmpty()) {
            throw new IllegalArgumentException("Evaluation benchmark cannot be empty");
        }
        int effectiveK = Math.max(1, k);
        double sumPrecision = 0.0;
        double sumRecall = 0.0;
        double sumMrr = 0.0;
        double sumNdcg = 0.0;
        List<Map<String, Object>> perQuery = new ArrayList<>();

        for (LabeledQuery item : benchmark) {
            SearchQuery sq = new SearchQuery(
                item.query(),
                mode,
                item.languageCodes(),
                List.of(),
                List.of(),
                List.of(),
                item.organizationId(),
                false,
                true,
                0,
                effectiveK
            );
            SearchResultPage page = searchService.search(sq, userId, isPlatformAdmin);
            List<UUID> retrievedRecordIds = page.results().stream()
                .map(GroupedSearchResult::groupId)
                .limit(effectiveK)
                .toList();

            double pAtK = precisionAtK(retrievedRecordIds, item.relevantGroupIds(), effectiveK);
            double rAtK = recallAtK(retrievedRecordIds, item.relevantGroupIds());
            double rr = reciprocalRank(retrievedRecordIds, item.relevantGroupIds());
            double ndcg = ndcgAtK(retrievedRecordIds, item.relevantGroupIds(), effectiveK);

            sumPrecision += pAtK;
            sumRecall += rAtK;
            sumMrr += rr;
            sumNdcg += ndcg;

            perQuery.add(Map.of(
                "query", item.query(),
                "precisionAtK", pAtK,
                "recallAtK", rAtK,
                "mrr", rr,
                "ndcgAtK", ndcg
            ));
        }

        int n = benchmark.size();
        EvaluationSummary summary = new EvaluationSummary(
            mode,
            effectiveK,
            n,
            sumPrecision / n,
            sumRecall / n,
            sumMrr / n,
            sumNdcg / n,
            perQuery
        );

        if (persistResult) {
            persistEvaluation(indexVersionId, datasetVersion, summary, userId);
        }
        return summary;
    }

    public static double precisionAtK(List<UUID> retrieved, Set<UUID> relevant, int k) {
        if (k <= 0 || retrieved.isEmpty()) return 0.0;
        long hits = retrieved.stream().limit(k).filter(relevant::contains).count();
        return (double) hits / k;
    }

    public static double recallAtK(List<UUID> retrieved, Set<UUID> relevant) {
        if (relevant.isEmpty()) return 0.0;
        long hits = retrieved.stream().filter(relevant::contains).count();
        return (double) hits / relevant.size();
    }

    public static double reciprocalRank(List<UUID> retrieved, Set<UUID> relevant) {
        for (int i = 0; i < retrieved.size(); i++) {
            if (relevant.contains(retrieved.get(i))) {
                return 1.0 / (i + 1);
            }
        }
        return 0.0;
    }

    public static double ndcgAtK(List<UUID> retrieved, Set<UUID> relevant, int k) {
        if (relevant.isEmpty() || retrieved.isEmpty()) return 0.0;
        double dcg = 0.0;
        int limit = Math.min(k, retrieved.size());
        for (int i = 0; i < limit; i++) {
            if (relevant.contains(retrieved.get(i))) {
                dcg += 1.0 / (Math.log(i + 2) / Math.log(2));
            }
        }
        double idcg = 0.0;
        int idealHits = Math.min(k, relevant.size());
        for (int i = 0; i < idealHits; i++) {
            idcg += 1.0 / (Math.log(i + 2) / Math.log(2));
        }
        return idcg == 0.0 ? 0.0 : dcg / idcg;
    }

    private void persistEvaluation(UUID indexVersionId, String datasetVersion, EvaluationSummary summary, UUID userId) {
        try {
            String detailsJson = objectMapper.writeValueAsString(Map.of("queries", summary.perQueryDetails()));
            jdbcTemplate.update(
                """
                INSERT INTO search_quality_evaluations (
                    id, index_version_id, dataset_version, search_mode, k_value,
                    precision_at_k, recall_at_k, mrr, ndcg_at_k, query_count,
                    details, evaluated_by, created_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?, NOW())
                """,
                UUID.randomUUID(),
                indexVersionId,
                datasetVersion != null ? datasetVersion : "default-v1",
                summary.mode().name(),
                summary.k(),
                summary.precisionAtK(),
                summary.recallAtK(),
                summary.mrr(),
                summary.ndcgAtK(),
                summary.queryCount(),
                detailsJson,
                userId
            );
        } catch (Exception ignored) {
        }
    }

    public record LabeledQuery(String query, List<String> languageCodes, UUID organizationId, Set<UUID> relevantGroupIds) {}

    public record EvaluationSummary(
        SearchMode mode,
        int k,
        int queryCount,
        double precisionAtK,
        double recallAtK,
        double mrr,
        double ndcgAtK,
        List<Map<String, Object>> perQueryDetails
    ) {}
}
