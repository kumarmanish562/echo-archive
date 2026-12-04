package com.echoarchive.search.infrastructure.persistence;

import com.echoarchive.search.domain.model.*;
import com.echoarchive.search.domain.repository.SearchIndexRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

@Repository
public class JdbcSearchIndexRepository implements SearchIndexRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcSearchIndexRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public IndexVersion createIndexVersion(IndexVersion v) {
        UUID id = v.id() != null ? v.id() : UUID.randomUUID();
        Instant now = v.createdAt() != null ? v.createdAt() : Instant.now();
        jdbcTemplate.update(
            """
            INSERT INTO search_index_versions (
                id, version_number, index_name, normalizer_version, chunker_version,
                embedding_provider, embedding_model, embedding_model_version, embedding_dimension,
                status, document_count, chunk_count, validation_report, created_by, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?, ?)
            """,
            id,
            v.versionNumber(),
            v.indexName(),
            v.normalizerVersion(),
            v.chunkerVersion(),
            v.embeddingProvider(),
            v.embeddingModel(),
            v.embeddingModelVersion(),
            v.embeddingDimension(),
            v.status().name(),
            v.documentCount(),
            v.chunkCount(),
            toJson(v.validationReport()),
            v.createdBy(),
            Timestamp.from(now)
        );
        return findIndexVersionById(id).orElseThrow();
    }

    @Override
    public Optional<IndexVersion> findIndexVersionById(UUID id) {
        var list = jdbcTemplate.query("SELECT * FROM search_index_versions WHERE id = ?", indexVersionMapper(), id);
        return list.stream().findFirst();
    }

    @Override
    public Optional<IndexVersion> findActiveIndexVersion() {
        var list = jdbcTemplate.query(
            "SELECT * FROM search_index_versions WHERE status = 'ACTIVE' ORDER BY version_number DESC LIMIT 1",
            indexVersionMapper()
        );
        return list.stream().findFirst();
    }

    @Override
    public List<IndexVersion> findAllIndexVersions() {
        return jdbcTemplate.query("SELECT * FROM search_index_versions ORDER BY version_number DESC", indexVersionMapper());
    }

    @Override
    public int nextVersionNumber() {
        Integer max = jdbcTemplate.queryForObject("SELECT COALESCE(MAX(version_number), 0) FROM search_index_versions", Integer.class);
        return (max == null ? 0 : max) + 1;
    }

    @Override
    @Transactional
    public void updateIndexVersionStatus(UUID id, IndexVersionStatus status, long docCount, long chunkCount, String validationReportJson) {
        jdbcTemplate.update(
            """
            UPDATE search_index_versions
            SET status = ?,
                document_count = ?,
                chunk_count = ?,
                validation_report = COALESCE(CAST(? AS jsonb), validation_report),
                validated_at = CASE WHEN ? = 'VALIDATED' THEN NOW() ELSE validated_at END
            WHERE id = ?
            """,
            status.name(),
            docCount,
            chunkCount,
            validationReportJson,
            status.name(),
            id
        );
    }

    @Override
    @Transactional
    public void activateIndexVersionAtomically(UUID targetVersionId) {
        IndexVersion target = findIndexVersionById(targetVersionId)
            .orElseThrow(() -> new SearchIndexRepositoryException("Index version not found: " + targetVersionId));
        if (target.status() != IndexVersionStatus.VALIDATED && target.status() != IndexVersionStatus.ACTIVE) {
            throw new SearchIndexRepositoryException(
                "Cannot activate unvalidated index version " + target.versionNumber() + " in status " + target.status()
            );
        }
        jdbcTemplate.update(
            "UPDATE search_index_versions SET status = 'RETIRED', retired_at = NOW() WHERE status = 'ACTIVE' AND id <> ?",
            targetVersionId
        );
        jdbcTemplate.update(
            "UPDATE search_index_versions SET status = 'ACTIVE', activated_at = NOW() WHERE id = ?",
            targetVersionId
        );
    }

    @Override
    @Transactional
    public KnowledgeDocument upsertKnowledgeDocument(KnowledgeDocument doc) {
        UUID docId = doc.id() != null ? doc.id() : UUID.randomUUID();
        Optional<UUID> existingId = jdbcTemplate.query(
            "SELECT id FROM knowledge_documents WHERE index_version_id = ? AND source_type = ? AND source_id = ?",
            (rs, rowNum) -> UUID.fromString(rs.getString("id")),
            doc.indexVersionId(),
            doc.sourceType().name(),
            doc.sourceId()
        ).stream().findFirst();

        if (existingId.isPresent()) {
            docId = existingId.get();
            jdbcTemplate.update(
                """
                UPDATE knowledge_documents
                SET source_version = ?, archive_record_id = ?, collection_id = ?, organization_id = ?,
                    category_id = ?, language_code = ?, title = ?, normalized_title = ?,
                    raw_content = ?, normalized_content = ?, content_hash = ?, normalizer_version = ?,
                    visibility = ?, source_status = ?, eligibility_status = ?,
                    provenance_summary = CAST(? AS jsonb), metadata = CAST(? AS jsonb), updated_at = NOW()
                WHERE id = ?
                """,
                doc.sourceVersion(),
                doc.archiveRecordId(),
                doc.collectionId(),
                doc.organizationId(),
                doc.categoryId(),
                doc.languageCode(),
                doc.title(),
                doc.normalizedTitle(),
                doc.rawContent(),
                doc.normalizedContent(),
                doc.contentHash(),
                doc.normalizerVersion(),
                doc.visibility(),
                doc.sourceStatus(),
                doc.eligibilityStatus().name(),
                toJson(doc.provenanceSummary()),
                toJson(doc.metadata()),
                docId
            );
        } else {
            jdbcTemplate.update(
                """
                INSERT INTO knowledge_documents (
                    id, index_version_id, source_type, source_id, source_version,
                    archive_record_id, collection_id, organization_id, category_id,
                    language_code, title, normalized_title, raw_content, normalized_content,
                    content_hash, normalizer_version, visibility, source_status, eligibility_status,
                    provenance_summary, metadata, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb), CAST(? AS jsonb), NOW(), NOW())
                """,
                docId,
                doc.indexVersionId(),
                doc.sourceType().name(),
                doc.sourceId(),
                doc.sourceVersion(),
                doc.archiveRecordId(),
                doc.collectionId(),
                doc.organizationId(),
                doc.categoryId(),
                doc.languageCode(),
                doc.title(),
                doc.normalizedTitle(),
                doc.rawContent(),
                doc.normalizedContent(),
                doc.contentHash(),
                doc.normalizerVersion(),
                doc.visibility(),
                doc.sourceStatus(),
                doc.eligibilityStatus().name(),
                toJson(doc.provenanceSummary()),
                toJson(doc.metadata())
            );
        }

        return new KnowledgeDocument(
            docId,
            doc.indexVersionId(),
            doc.sourceType(),
            doc.sourceId(),
            doc.sourceVersion(),
            doc.archiveRecordId(),
            doc.collectionId(),
            doc.organizationId(),
            doc.categoryId(),
            doc.languageCode(),
            doc.title(),
            doc.normalizedTitle(),
            doc.rawContent(),
            doc.normalizedContent(),
            doc.contentHash(),
            doc.normalizerVersion(),
            doc.visibility(),
            doc.sourceStatus(),
            doc.eligibilityStatus(),
            doc.provenanceSummary(),
            doc.metadata(),
            doc.createdAt(),
            Instant.now()
        );
    }

    @Override
    public Optional<KnowledgeDocument> findKnowledgeDocument(UUID indexVersionId, KnowledgeSourceType sourceType, UUID sourceId) {
        return jdbcTemplate.query(
            "SELECT * FROM knowledge_documents WHERE index_version_id = ? AND source_type = ? AND source_id = ?",
            knowledgeDocumentMapper(),
            indexVersionId,
            sourceType.name(),
            sourceId
        ).stream().findFirst();
    }

    @Override
    @Transactional
    public void replaceChunksAndEmbeddings(UUID documentId, List<KnowledgeChunk> chunks, List<ChunkEmbedding> embeddings) {
        jdbcTemplate.update("DELETE FROM knowledge_chunks WHERE document_id = ?", documentId);

        Map<UUID, ChunkEmbedding> embeddingByChunk = new HashMap<>();
        for (ChunkEmbedding emb : embeddings) {
            embeddingByChunk.put(emb.chunkId(), emb);
        }

        for (KnowledgeChunk c : chunks) {
            jdbcTemplate.update(
                """
                INSERT INTO knowledge_chunks (
                    id, index_version_id, document_id, source_type, source_id, source_version,
                    archive_record_id, collection_id, organization_id, category_id, language_code,
                    chunk_index, chunk_type, title, original_excerpt, normalized_text, chunk_hash,
                    token_estimate, page_number, start_time_ms, end_time_ms, segment_id,
                    paragraph_index, speaker_label, claim_id, term_id,
                    provenance_summary, metadata, created_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb), CAST(? AS jsonb), NOW())
                """,
                c.id(),
                c.indexVersionId(),
                documentId,
                c.sourceType().name(),
                c.sourceId(),
                c.sourceVersion(),
                c.archiveRecordId(),
                c.collectionId(),
                c.organizationId(),
                c.categoryId(),
                c.languageCode(),
                c.chunkIndex(),
                c.chunkType().name(),
                c.title(),
                c.originalExcerpt(),
                c.normalizedText(),
                c.chunkHash(),
                c.tokenEstimate(),
                c.pageNumber(),
                c.startTimeMs(),
                c.endTimeMs(),
                c.segmentId(),
                c.paragraphIndex(),
                c.speakerLabel(),
                c.claimId(),
                c.termId(),
                toJson(c.provenanceSummary()),
                toJson(c.metadata())
            );

            ChunkEmbedding emb = embeddingByChunk.get(c.id());
            if (emb != null) {
                jdbcTemplate.update(
                    """
                    INSERT INTO chunk_embeddings (
                        id, chunk_id, index_version_id, embedding_provider, embedding_model,
                        embedding_model_version, embedding_dimension, embedding, generation_metadata, created_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, CAST(? AS vector), CAST(? AS jsonb), NOW())
                    """,
                    emb.id() != null ? emb.id() : UUID.randomUUID(),
                    c.id(),
                    emb.indexVersionId(),
                    emb.embeddingProvider(),
                    emb.embeddingModel(),
                    emb.embeddingModelVersion(),
                    emb.embeddingDimension(),
                    formatVectorLiteral(emb.vector()),
                    toJson(emb.generationMetadata())
                );
            }
        }
    }

    @Override
    @Transactional
    public void deleteDocumentFromIndex(UUID indexVersionId, KnowledgeSourceType sourceType, UUID sourceId) {
        jdbcTemplate.update(
            "DELETE FROM knowledge_documents WHERE index_version_id = ? AND source_type = ? AND source_id = ?",
            indexVersionId,
            sourceType.name(),
            sourceId
        );
    }

    @Override
    public long countDocumentsByVersion(UUID indexVersionId) {
        Long count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM knowledge_documents WHERE index_version_id = ? AND eligibility_status = 'ELIGIBLE'",
            Long.class,
            indexVersionId
        );
        return count != null ? count : 0L;
    }

    @Override
    public long countChunksByVersion(UUID indexVersionId) {
        Long count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM knowledge_chunks WHERE index_version_id = ?",
            Long.class,
            indexVersionId
        );
        return count != null ? count : 0L;
    }

    @Override
    public long countChunksMissingEmbedding(UUID indexVersionId) {
        Long count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*) FROM knowledge_chunks kc
            LEFT JOIN chunk_embeddings ce ON ce.chunk_id = kc.id AND ce.index_version_id = kc.index_version_id
            WHERE kc.index_version_id = ? AND ce.id IS NULL
            """,
            Long.class,
            indexVersionId
        );
        return count != null ? count : 0L;
    }

    @Override
    public long countMismatchedDimensionEmbeddings(UUID indexVersionId, int expectedDimension) {
        Long count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM chunk_embeddings WHERE index_version_id = ? AND embedding_dimension <> ?",
            Long.class,
            indexVersionId,
            expectedDimension
        );
        return count != null ? count : 0L;
    }

    public static String formatVectorLiteral(float[] vector) {
        StringBuilder sb = new StringBuilder(vector.length * 8 + 2);
        sb.append('[');
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(vector[i]);
        }
        sb.append(']');
        return sb.toString();
    }

    private String toJson(Object value) {
        if (value == null) return "{}";
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }

    private RowMapper<IndexVersion> indexVersionMapper() {
        return (rs, rowNum) -> new IndexVersion(
            UUID.fromString(rs.getString("id")),
            rs.getInt("version_number"),
            rs.getString("index_name"),
            rs.getString("normalizer_version"),
            rs.getString("chunker_version"),
            rs.getString("embedding_provider"),
            rs.getString("embedding_model"),
            rs.getString("embedding_model_version"),
            rs.getInt("embedding_dimension"),
            IndexVersionStatus.valueOf(rs.getString("status")),
            rs.getLong("document_count"),
            rs.getLong("chunk_count"),
            parseMap(rs.getString("validation_report")),
            toUuid(rs.getString("created_by")),
            toInstant(rs.getTimestamp("created_at")),
            toInstant(rs.getTimestamp("validated_at")),
            toInstant(rs.getTimestamp("activated_at")),
            toInstant(rs.getTimestamp("retired_at"))
        );
    }

    private RowMapper<KnowledgeDocument> knowledgeDocumentMapper() {
        return (rs, rowNum) -> new KnowledgeDocument(
            UUID.fromString(rs.getString("id")),
            UUID.fromString(rs.getString("index_version_id")),
            KnowledgeSourceType.valueOf(rs.getString("source_type")),
            UUID.fromString(rs.getString("source_id")),
            rs.getInt("source_version"),
            toUuid(rs.getString("archive_record_id")),
            toUuid(rs.getString("collection_id")),
            UUID.fromString(rs.getString("organization_id")),
            toUuid(rs.getString("category_id")),
            rs.getString("language_code"),
            rs.getString("title"),
            rs.getString("normalized_title"),
            rs.getString("raw_content"),
            rs.getString("normalized_content"),
            rs.getString("content_hash"),
            rs.getString("normalizer_version"),
            rs.getString("visibility"),
            rs.getString("source_status"),
            KnowledgeDocument.EligibilityStatus.valueOf(rs.getString("eligibility_status")),
            parseProvenance(rs.getString("provenance_summary")),
            parseMap(rs.getString("metadata")),
            toInstant(rs.getTimestamp("created_at")),
            toInstant(rs.getTimestamp("updated_at"))
        );
    }

    private Map<String, Object> parseMap(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    private ProvenanceSummary parseProvenance(String json) {
        if (json == null || json.isBlank()) return ProvenanceSummary.empty();
        try {
            return objectMapper.readValue(json, ProvenanceSummary.class);
        } catch (Exception e) {
            return ProvenanceSummary.empty();
        }
    }

    private UUID toUuid(String raw) {
        return raw != null ? UUID.fromString(raw) : null;
    }

    private Instant toInstant(Timestamp ts) {
        return ts != null ? ts.toInstant() : null;
    }
}
