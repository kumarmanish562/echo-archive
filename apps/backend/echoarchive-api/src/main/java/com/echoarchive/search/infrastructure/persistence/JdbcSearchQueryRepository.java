package com.echoarchive.search.infrastructure.persistence;

import com.echoarchive.search.domain.model.*;
import com.echoarchive.search.domain.repository.SearchQueryRepository;
import com.echoarchive.search.domain.service.RrfRankingService.RankedCandidate;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.*;

@Repository
public class JdbcSearchQueryRepository implements SearchQueryRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcSearchQueryRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<RankedCandidate> searchKeyword(
        SearchQuery query,
        IndexVersion activeIndex,
        UUID userId,
        boolean isPlatformAdmin,
        int candidateLimit
    ) {
        if (query.query() == null || query.query().isBlank()) {
            return List.of();
        }
        String qText = query.query().trim();
        String likePattern = "%" + qText + "%";

        List<Object> params = new ArrayList<>();
        // SELECT params: ts_headline(query), ts_rank_cd(query), likePattern, qText
        params.add(qText);
        params.add(qText);
        params.add(likePattern);
        params.add(qText);

        StringBuilder sql = new StringBuilder("""
            SELECT kc.*,
                   ts_headline(
                       'simple',
                       kc.original_excerpt,
                       websearch_to_tsquery('simple', ?),
                       'StartSel=<mark>, StopSel=</mark>, MaxFragments=2, MaxWords=32, MinWords=10'
                   ) AS highlighted_excerpt,
                   (
                       COALESCE(ts_rank_cd(kc.search_tsv, websearch_to_tsquery('simple', ?)), 0) * 2.0
                       + CASE WHEN LOWER(COALESCE(kc.title, '')) LIKE LOWER(?) THEN 1.25 ELSE 0.0 END
                       + COALESCE(similarity(kc.normalized_text, ?), 0)
                   ) AS raw_score
            FROM knowledge_chunks kc
            LEFT JOIN search_source_policies ssp ON ssp.source_type = kc.source_type AND ssp.source_id = kc.source_id
            LEFT JOIN collections col ON col.id = kc.collection_id
            LEFT JOIN archive_records ar ON ar.id = kc.archive_record_id
            WHERE kc.index_version_id = ?
            """);
        params.add(activeIndex.id());

        sql.append(SearchPermissionSqlHelper.liveAuthorizationPredicate(userId, isPlatformAdmin, params));
        appendFilters(query, sql, params);

        sql.append("""
             AND (
                 kc.search_tsv @@ websearch_to_tsquery('simple', ?)
                 OR LOWER(COALESCE(kc.title, '')) LIKE LOWER(?)
                 OR LOWER(kc.normalized_text) LIKE LOWER(?)
                 OR similarity(kc.normalized_text, ?) > 0.12
             )
            ORDER BY raw_score DESC, kc.id ASC
            LIMIT ?
            """);
        params.add(qText);
        params.add(likePattern);
        params.add(likePattern);
        params.add(qText);
        params.add(candidateLimit);

        return jdbcTemplate.query(sql.toString(), candidateRowMapper(true), params.toArray());
    }

    @Override
    public List<RankedCandidate> searchSemantic(
        SearchQuery query,
        float[] queryVector,
        IndexVersion activeIndex,
        UUID userId,
        boolean isPlatformAdmin,
        int candidateLimit
    ) {
        int dim = activeIndex.embeddingDimension();
        if (queryVector == null || queryVector.length != dim) {
            throw new IllegalArgumentException(
                "Query vector dimension mismatch: index requires " + dim + ", got " + (queryVector == null ? 0 : queryVector.length)
            );
        }
        String vecLiteral = JdbcSearchIndexRepository.formatVectorLiteral(queryVector);

        List<Object> params = new ArrayList<>();
        params.add(vecLiteral);

        StringBuilder sql = new StringBuilder("""
            SELECT kc.*,
                   kc.original_excerpt AS highlighted_excerpt,
                   (1.0 - (ce.embedding::vector(%d) <=> CAST(? AS vector(%d)))) AS raw_score
            FROM knowledge_chunks kc
            JOIN chunk_embeddings ce ON ce.chunk_id = kc.id AND ce.index_version_id = kc.index_version_id
            LEFT JOIN search_source_policies ssp ON ssp.source_type = kc.source_type AND ssp.source_id = kc.source_id
            LEFT JOIN collections col ON col.id = kc.collection_id
            LEFT JOIN archive_records ar ON ar.id = kc.archive_record_id
            WHERE kc.index_version_id = ?
              AND ce.embedding_model = ?
              AND ce.embedding_model_version = ?
              AND ce.embedding_dimension = ?
            """.formatted(dim, dim));
        params.add(activeIndex.id());
        params.add(activeIndex.embeddingModel());
        params.add(activeIndex.embeddingModelVersion());
        params.add(dim);

        sql.append(SearchPermissionSqlHelper.liveAuthorizationPredicate(userId, isPlatformAdmin, params));
        appendFilters(query, sql, params);

        sql.append("""
            ORDER BY (ce.embedding::vector(%d) <=> CAST(? AS vector(%d))) ASC, kc.id ASC
            LIMIT ?
            """.formatted(dim, dim));
        params.add(vecLiteral);
        params.add(candidateLimit);

        return jdbcTemplate.query(sql.toString(), candidateRowMapper(false), params.toArray());
    }

    @Override
    public Optional<KnowledgeChunk> findChunkById(UUID chunkId) {
        return jdbcTemplate.query(
            "SELECT * FROM knowledge_chunks WHERE id = ?",
            chunkRowMapper(),
            chunkId
        ).stream().findFirst();
    }

    @Override
    public List<KnowledgeChunk> findChunksBySource(KnowledgeSourceType sourceType, UUID sourceId, UUID indexVersionId) {
        return jdbcTemplate.query(
            """
            SELECT * FROM knowledge_chunks
            WHERE index_version_id = ? AND source_type = ? AND source_id = ?
            ORDER BY chunk_index ASC
            """,
            chunkRowMapper(),
            indexVersionId,
            sourceType.name(),
            sourceId
        );
    }

    @Override
    public boolean isChunkAuthorizedForUser(UUID chunkId, UUID userId, boolean isPlatformAdmin) {
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
            SELECT COUNT(*) FROM knowledge_chunks kc
            LEFT JOIN search_source_policies ssp ON ssp.source_type = kc.source_type AND ssp.source_id = kc.source_id
            LEFT JOIN collections col ON col.id = kc.collection_id
            LEFT JOIN archive_records ar ON ar.id = kc.archive_record_id
            WHERE kc.id = ?
            """);
        params.add(chunkId);
        sql.append(SearchPermissionSqlHelper.liveAuthorizationPredicate(userId, isPlatformAdmin, params));
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, params.toArray());
        return count != null && count > 0;
    }

    @Override
    public boolean isSourceAuthorizedForUser(KnowledgeSourceType sourceType, UUID sourceId, UUID userId, boolean isPlatformAdmin) {
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
            SELECT COUNT(*) FROM knowledge_chunks kc
            LEFT JOIN search_source_policies ssp ON ssp.source_type = kc.source_type AND ssp.source_id = kc.source_id
            LEFT JOIN collections col ON col.id = kc.collection_id
            LEFT JOIN archive_records ar ON ar.id = kc.archive_record_id
            WHERE kc.source_type = ? AND kc.source_id = ?
            """);
        params.add(sourceType.name());
        params.add(sourceId);
        sql.append(SearchPermissionSqlHelper.liveAuthorizationPredicate(userId, isPlatformAdmin, params));
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, params.toArray());
        return count != null && count > 0;
    }

    @Override
    public void recordSearchAudit(
        UUID userId,
        UUID organizationId,
        String queryText,
        SearchMode mode,
        String languageFilter,
        int resultCount,
        long latencyMs,
        UUID indexVersionId
    ) {
        jdbcTemplate.update(
            """
            INSERT INTO search_query_audit_logs (
                id, user_id, organization_id, query_text, search_mode,
                language_filter, result_count, latency_ms, index_version_id, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())
            """,
            UUID.randomUUID(),
            userId,
            organizationId,
            queryText != null && queryText.length() > 1000 ? queryText.substring(0, 1000) : queryText,
            mode.name(),
            languageFilter,
            resultCount,
            latencyMs,
            indexVersionId
        );
    }

    private void appendFilters(SearchQuery query, StringBuilder sql, List<Object> params) {
        if (query.organizationId() != null) {
            sql.append(" AND kc.organization_id = ? ");
            params.add(query.organizationId());
        }
        if (!query.languageCodes().isEmpty()) {
            sql.append(" AND kc.language_code IN (").append(placeholders(query.languageCodes().size())).append(") ");
            params.addAll(query.languageCodes());
        }
        if (!query.categoryIds().isEmpty()) {
            sql.append(" AND kc.category_id IN (").append(placeholders(query.categoryIds().size())).append(") ");
            params.addAll(query.categoryIds());
        }
        if (!query.collectionIds().isEmpty()) {
            sql.append(" AND kc.collection_id IN (").append(placeholders(query.collectionIds().size())).append(") ");
            params.addAll(query.collectionIds());
        }
        if (!query.sourceTypes().isEmpty()) {
            sql.append(" AND kc.source_type IN (").append(placeholders(query.sourceTypes().size())).append(") ");
            query.sourceTypes().forEach(st -> params.add(st.name()));
        }
        if (query.verifiedOnly()) {
            sql.append(" AND (kc.provenance_summary->>'verificationStatus') = 'VERIFIED' ");
        }
    }

    private String placeholders(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }

    private RowMapper<RankedCandidate> candidateRowMapper(boolean isKeyword) {
        RowMapper<KnowledgeChunk> chunkMapper = chunkRowMapper();
        return (rs, rowNum) -> {
            KnowledgeChunk chunk = chunkMapper.mapRow(rs, rowNum);
            String highlighted = rs.getString("highlighted_excerpt");
            double rawScore = rs.getDouble("raw_score");
            SearchHit hit = new SearchHit(
                chunk.id(),
                chunk.indexVersionId(),
                chunk.sourceType(),
                chunk.sourceId(),
                chunk.sourceVersion(),
                chunk.archiveRecordId(),
                chunk.collectionId(),
                chunk.organizationId(),
                chunk.categoryId(),
                chunk.languageCode(),
                chunk.chunkType(),
                chunk.title(),
                chunk.originalExcerpt(),
                highlighted != null && !highlighted.isBlank() ? highlighted : chunk.originalExcerpt(),
                rawScore,
                isKeyword ? rawScore : null,
                isKeyword ? null : rawScore,
                null,
                null,
                List.of(isKeyword ? "KEYWORD" : "SEMANTIC"),
                chunk.toSourceReference(),
                chunk.provenanceSummary()
            );
            return new RankedCandidate(hit, rawScore);
        };
    }

    private RowMapper<KnowledgeChunk> chunkRowMapper() {
        return (rs, rowNum) -> mapChunk(rs);
    }

    private KnowledgeChunk mapChunk(ResultSet rs) throws SQLException {
        return new KnowledgeChunk(
            UUID.fromString(rs.getString("id")),
            UUID.fromString(rs.getString("index_version_id")),
            UUID.fromString(rs.getString("document_id")),
            KnowledgeSourceType.valueOf(rs.getString("source_type")),
            UUID.fromString(rs.getString("source_id")),
            rs.getInt("source_version"),
            toUuid(rs.getString("archive_record_id")),
            toUuid(rs.getString("collection_id")),
            UUID.fromString(rs.getString("organization_id")),
            toUuid(rs.getString("category_id")),
            rs.getString("language_code"),
            rs.getInt("chunk_index"),
            ChunkType.valueOf(rs.getString("chunk_type")),
            rs.getString("title"),
            rs.getString("original_excerpt"),
            rs.getString("normalized_text"),
            rs.getString("chunk_hash"),
            rs.getInt("token_estimate"),
            (Integer) rs.getObject("page_number"),
            rs.getObject("start_time_ms") != null ? rs.getLong("start_time_ms") : null,
            rs.getObject("end_time_ms") != null ? rs.getLong("end_time_ms") : null,
            toUuid(rs.getString("segment_id")),
            (Integer) rs.getObject("paragraph_index"),
            rs.getString("speaker_label"),
            toUuid(rs.getString("claim_id")),
            toUuid(rs.getString("term_id")),
            parseProvenance(rs.getString("provenance_summary")),
            parseMap(rs.getString("metadata")),
            toInstant(rs.getTimestamp("created_at"))
        );
    }

    private ProvenanceSummary parseProvenance(String json) {
        if (json == null || json.isBlank()) return ProvenanceSummary.empty();
        try {
            return objectMapper.readValue(json, ProvenanceSummary.class);
        } catch (Exception e) {
            return ProvenanceSummary.empty();
        }
    }

    private Map<String, Object> parseMap(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    private UUID toUuid(String raw) {
        return raw != null ? UUID.fromString(raw) : null;
    }

    private java.time.Instant toInstant(Timestamp ts) {
        return ts != null ? ts.toInstant() : null;
    }
}
