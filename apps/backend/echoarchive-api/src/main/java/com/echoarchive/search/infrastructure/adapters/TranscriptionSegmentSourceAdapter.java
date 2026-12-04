package com.echoarchive.search.infrastructure.adapters;

import com.echoarchive.search.domain.model.KnowledgeDocument;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.port.KnowledgeSourceAdapter;
import com.echoarchive.search.domain.port.TextNormalizer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;

/**
 * Extracts approved transcription segments while preserving timestamps, speaker labels, and segment IDs.
 */
@Component
public class TranscriptionSegmentSourceAdapter implements KnowledgeSourceAdapter {

    private final JdbcTemplate jdbcTemplate;
    private final TextNormalizer normalizer;
    private final ProvenanceLookupHelper provenanceLookup;

    public TranscriptionSegmentSourceAdapter(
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
        return KnowledgeSourceType.TRANSCRIPTION_SEGMENT;
    }

    @Override
    public Optional<KnowledgeDocument> extractById(UUID sourceId, UUID indexVersionId) {
        return queryTranscriptions("WHERE t.id = ?", indexVersionId, sourceId).stream().findFirst();
    }

    @Override
    public List<KnowledgeDocument> extractByArchiveRecord(UUID archiveRecordId, UUID indexVersionId) {
        return queryTranscriptions("WHERE t.archive_record_id = ?", indexVersionId, archiveRecordId);
    }

    @Override
    public List<KnowledgeDocument> extractAllCandidates(UUID organizationId, UUID indexVersionId) {
        if (organizationId != null) {
            return queryTranscriptions("WHERE ar.organization_id = ?", indexVersionId, organizationId);
        }
        return queryTranscriptions("", indexVersionId);
    }

    private List<KnowledgeDocument> queryTranscriptions(String whereClause, UUID indexVersionId, Object... args) {
        String sql = """
            SELECT t.id, t.archive_record_id, t.media_asset_id, t.status, t.version, t.full_text,
                   COALESCE(l.code, 'en') AS language_code,
                   ar.organization_id, ar.collection_id, ar.category_id, ar.title, ar.visibility,
                   ar.status AS record_status
            FROM transcriptions t
            JOIN archive_records ar ON ar.id = t.archive_record_id
            LEFT JOIN languages l ON l.id = t.language_id
            """ + whereClause;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            UUID txId = UUID.fromString(rs.getString("id"));
            UUID recordId = UUID.fromString(rs.getString("archive_record_id"));
            String title = Objects.toString(rs.getString("title"), "Transcription");

            List<Map<String, Object>> segments = jdbcTemplate.query(
                """
                SELECT id, sequence_number, start_time_ms, end_time_ms, text, speaker_label
                FROM transcription_segments
                WHERE transcription_id = ?
                ORDER BY sequence_number ASC
                """,
                (srs, idx) -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("segmentId", srs.getString("id"));
                    m.put("sequenceNumber", srs.getInt("sequence_number"));
                    m.put("startTimeMs", srs.getLong("start_time_ms"));
                    m.put("endTimeMs", srs.getLong("end_time_ms"));
                    m.put("text", srs.getString("text"));
                    if (srs.getString("speaker_label") != null) {
                        m.put("speakerLabel", srs.getString("speaker_label"));
                    }
                    return m;
                },
                txId
            );

            String rawContent;
            if (!segments.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (Map<String, Object> seg : segments) {
                    if (sb.length() > 0) sb.append('\n');
                    sb.append(Objects.toString(seg.get("text"), ""));
                }
                rawContent = sb.toString();
            } else {
                rawContent = Objects.toString(rs.getString("full_text"), "");
            }

            String effectiveStatus = !"PUBLISHED".equalsIgnoreCase(rs.getString("record_status"))
                ? rs.getString("record_status")
                : rs.getString("status");

            Map<String, Object> metadata = new LinkedHashMap<>();
            if (rs.getString("media_asset_id") != null) metadata.put("mediaAssetId", rs.getString("media_asset_id"));
            metadata.put("segments", segments);

            String normalizedContent = normalizer.normalize(rawContent);
            return new KnowledgeDocument(
                null,
                indexVersionId,
                KnowledgeSourceType.TRANSCRIPTION_SEGMENT,
                txId,
                rs.getInt("version"),
                recordId,
                UUID.fromString(rs.getString("collection_id")),
                UUID.fromString(rs.getString("organization_id")),
                rs.getString("category_id") != null ? UUID.fromString(rs.getString("category_id")) : null,
                rs.getString("language_code"),
                title,
                normalizer.normalize(title),
                rawContent,
                normalizedContent,
                normalizer.sha256(normalizedContent),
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
