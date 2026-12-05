package com.echoarchive.ai.infrastructure.persistence;

import com.echoarchive.ai.domain.model.Evidence;
import com.echoarchive.ai.domain.port.RagRetrievalPort;
import com.echoarchive.search.domain.model.*;
import com.echoarchive.search.domain.service.HybridSearchService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/**
 * Integrates Phase 10 RAG retrieval directly with Phase 09 HybridSearchService.
 * Applies historical-period filtering and detects access-restricted matches safely without leaking text.
 */
@Component
public class Phase09RagRetrievalAdapter implements RagRetrievalPort {

    private final HybridSearchService hybridSearchService;
    private final JdbcTemplate jdbcTemplate;

    public Phase09RagRetrievalAdapter(HybridSearchService hybridSearchService, JdbcTemplate jdbcTemplate) {
        this.hybridSearchService = hybridSearchService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public RetrievalOutcome retrieve(
        List<String> queries,
        RetrievalFilter filter,
        UUID userId,
        boolean isPlatformAdmin,
        int maxCandidates
    ) {
        if (queries == null || queries.isEmpty()) {
            return new RetrievalOutcome(List.of(), false);
        }

        RetrievalFilter f = filter != null ? filter : RetrievalFilter.empty();
        Map<UUID, SearchHit> mergedHits = new LinkedHashMap<>();

        for (String q : queries) {
            if (q == null || q.isBlank()) {
                continue;
            }
            SearchQuery searchQuery = new SearchQuery(
                q,
                f.mode() != null ? f.mode() : SearchMode.HYBRID,
                f.languages(),
                f.categoryIds(),
                f.collectionIds(),
                f.sourceTypes(),
                f.organizationId(),
                f.verifiedOnly(),
                false,
                0,
                Math.min(100, Math.max(10, maxCandidates))
            );
            SearchResultPage page = hybridSearchService.search(searchQuery, userId, isPlatformAdmin);
            for (GroupedSearchResult group : page.results()) {
                for (SearchHit hit : group.chunks()) {
                    mergedHits.merge(hit.chunkId(), hit, (existing, incoming) ->
                        incoming.score() > existing.score() ? incoming : existing);
                }
            }
        }

        List<SearchHit> hitList = new ArrayList<>(mergedHits.values());
        if (f.historicalPeriodIds() != null && !f.historicalPeriodIds().isEmpty()) {
            Set<UUID> allowedRecords = findRecordIdsInHistoricalPeriods(f.historicalPeriodIds());
            hitList = hitList.stream()
                .filter(h -> h.archiveRecordId() != null && allowedRecords.contains(h.archiveRecordId()))
                .toList();
        }

        List<Evidence> evidenceList = new ArrayList<>();
        int rank = 1;
        for (SearchHit hit : hitList) {
            if (evidenceList.size() >= maxCandidates) {
                break;
            }
            UUID knowledgeDocId = lookupDocumentId(hit.chunkId());
            ProvenanceSummary prov = hit.provenanceSummary() != null ? hit.provenanceSummary() : ProvenanceSummary.empty();
            boolean isTranslated = hit.sourceType() == KnowledgeSourceType.TRANSLATION;
            evidenceList.add(new Evidence(
                "cand-" + rank,
                null,
                knowledgeDocId,
                hit.archiveRecordId(),
                hit.chunkId(),
                hit.organizationId(),
                hit.collectionId(),
                hit.sourceType(),
                hit.sourceId(),
                hit.sourceVersion(),
                hit.languageCode(),
                hit.title(),
                hit.excerpt(),
                hit.sourceReference(),
                prov.verificationStatus(),
                "PUBLISHED",
                hit.score(),
                rank++,
                sha256(hit.excerpt()),
                isTranslated,
                prov
            ));
        }

        boolean restrictedMatched = false;
        if (evidenceList.isEmpty() && !queries.isEmpty()) {
            restrictedMatched = hasRestrictedMatchSignal(queries.get(0));
        }
        return new RetrievalOutcome(evidenceList, restrictedMatched);
    }

    private Set<UUID> findRecordIdsInHistoricalPeriods(List<UUID> periodIds) {
        String placeholders = String.join(",", Collections.nCopies(periodIds.size(), "?"));
        List<UUID> ids = jdbcTemplate.queryForList(
            "SELECT id FROM archive_records WHERE historical_period_id IN (" + placeholders + ")",
            UUID.class,
            periodIds.toArray()
        );
        return new HashSet<>(ids);
    }

    private UUID lookupDocumentId(UUID chunkId) {
        if (chunkId == null) return null;
        List<UUID> docs = jdbcTemplate.queryForList(
            "SELECT document_id FROM knowledge_chunks WHERE id = ?",
            UUID.class,
            chunkId
        );
        return docs.isEmpty() ? null : docs.get(0);
    }

    private boolean hasRestrictedMatchSignal(String query) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM knowledge_chunks kc
                LEFT JOIN search_source_policies ssp ON ssp.source_type = kc.source_type AND ssp.source_id = kc.source_id
                LEFT JOIN archive_records ar ON ar.id = kc.archive_record_id
                WHERE kc.search_tsv @@ websearch_to_tsquery('simple', ?)
                  AND (
                      ssp.ai_indexing_allowed = FALSE
                      OR ssp.cultural_sensitivity IN ('SACRED_RESTRICTED', 'CONFIDENTIAL')
                      OR ar.visibility = 'RESTRICTED'
                  )
                """,
                Integer.class,
                query
            );
            return count != null && count > 0;
        } catch (Exception ex) {
            return false;
        }
    }

    private String sha256(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest((text == null ? "" : text).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return "hash-unavailable";
        }
    }
}
