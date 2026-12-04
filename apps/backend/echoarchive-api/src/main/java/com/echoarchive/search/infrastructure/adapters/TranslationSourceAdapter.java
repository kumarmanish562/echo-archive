package com.echoarchive.search.infrastructure.adapters;

import com.echoarchive.search.domain.model.KnowledgeDocument;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.port.KnowledgeSourceAdapter;
import com.echoarchive.search.domain.port.TextNormalizer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;

@Component
public class TranslationSourceAdapter implements KnowledgeSourceAdapter {

    private final JdbcTemplate jdbcTemplate;
    private final TextNormalizer normalizer;
    private final ProvenanceLookupHelper provenanceLookup;

    public TranslationSourceAdapter(
        JdbcTemplate jdbcTemplate,
        TextNormalizer normalizer,
        ProvenanceLookupHelper provenanceLookup
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.normalizer = normalizer;
        this.provenanceLookup = provenanceLookup;
    }

    @Override
    public KnowledgeSourceType sourceType() {
        return KnowledgeSourceType.TRANSLATION;
    }

    @Override
    public Optional<KnowledgeDocument> extractById(UUID sourceId, UUID indexVersionId) {
        return queryTranslations("WHERE tr.id = ?", indexVersionId, sourceId).stream().findFirst();
    }

    @Override
    public List<KnowledgeDocument> extractByArchiveRecord(UUID archiveRecordId, UUID indexVersionId) {
        return queryTranslations("WHERE t.archive_record_id = ?", indexVersionId, archiveRecordId);
    }

    @Override
    public List<KnowledgeDocument> extractAllCandidates(UUID organizationId, UUID indexVersionId) {
        if (organizationId != null) {
            return queryTranslations("WHERE ar.organization_id = ?", indexVersionId, organizationId);
        }
        return queryTranslations("", indexVersionId);
    }

    private List<KnowledgeDocument> queryTranslations(String whereClause, UUID indexVersionId, Object... args) {
        String sql = """
            SELECT tr.id, tr.source_transcription_id, tr.translated_text, tr.status, tr.version,
                   COALESCE(tl.code, 'en') AS target_language_code,
                   t.archive_record_id, ar.organization_id, ar.collection_id, ar.category_id,
                   ar.title, ar.visibility, ar.status AS record_status
            FROM translations tr
            JOIN transcriptions t ON t.id = tr.source_transcription_id
            JOIN archive_records ar ON ar.id = t.archive_record_id
            LEFT JOIN languages tl ON tl.id = tr.target_language_id
            """ + whereClause;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            UUID trId = UUID.fromString(rs.getString("id"));
            UUID recordId = UUID.fromString(rs.getString("archive_record_id"));
            String title = Objects.toString(rs.getString("title"), "Translation");
            String rawContent = Objects.toString(rs.getString("translated_text"), "");
            String effectiveStatus = !"PUBLISHED".equalsIgnoreCase(rs.getString("record_status"))
                ? rs.getString("record_status")
                : rs.getString("status");

            Map<String, Object> metadata = Map.of(
                "sourceTranscriptionId", rs.getString("source_transcription_id")
            );
            String normalized = normalizer.normalize(rawContent);
            return new KnowledgeDocument(
                null,
                indexVersionId,
                KnowledgeSourceType.TRANSLATION,
                trId,
                rs.getInt("version"),
                recordId,
                UUID.fromString(rs.getString("collection_id")),
                UUID.fromString(rs.getString("organization_id")),
                rs.getString("category_id") != null ? UUID.fromString(rs.getString("category_id")) : null,
                rs.getString("target_language_code"),
                title,
                normalizer.normalize(title),
                rawContent,
                normalized,
                normalizer.sha256(normalized),
                normalizer.version(),
                rs.getString("visibility"),
                effectiveStatus,
                KnowledgeDocument.EligibilityStatus.ELIGIBLE,
                provenanceLookup.loadForRecord(recordId),
                metadata,
                Instant.now(),
                Instant.now()
            );
        }, args);
    }
}
