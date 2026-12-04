package com.echoarchive.search.infrastructure.adapters;

import com.echoarchive.search.domain.model.KnowledgeDocument;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.port.KnowledgeSourceAdapter;
import com.echoarchive.search.domain.port.TextNormalizer;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;

/**
 * Extracts approved PDF / OCR processing results preserving page markers ([Page N])
 * for page-aware chunking and PDF deep-linking.
 */
@Component
public class PdfProcessingSourceAdapter implements KnowledgeSourceAdapter {

    private final JdbcTemplate jdbcTemplate;
    private final TextNormalizer normalizer;
    private final ProvenanceLookupHelper provenanceLookup;
    private final ObjectMapper objectMapper;

    public PdfProcessingSourceAdapter(
        JdbcTemplate jdbcTemplate,
        TextNormalizer normalizer,
        ProvenanceLookupHelper provenanceLookup,
        ObjectMapper objectMapper
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.normalizer = normalizer;
        this.provenanceLookup = provenanceLookup;
        this.objectMapper = objectMapper;
    }

    @Override
    public KnowledgeSourceType sourceType() {
        return KnowledgeSourceType.PDF_DOCUMENT;
    }

    @Override
    public Optional<KnowledgeDocument> extractById(UUID sourceId, UUID indexVersionId) {
        return queryResults("AND pr.id = ?", indexVersionId, sourceId).stream().findFirst();
    }

    @Override
    public List<KnowledgeDocument> extractByArchiveRecord(UUID archiveRecordId, UUID indexVersionId) {
        return queryResults("AND ma.archive_record_id = ?", indexVersionId, archiveRecordId);
    }

    @Override
    public List<KnowledgeDocument> extractAllCandidates(UUID organizationId, UUID indexVersionId) {
        if (organizationId != null) {
            return queryResults("AND ar.organization_id = ?", indexVersionId, organizationId);
        }
        return queryResults("", indexVersionId);
    }

    private List<KnowledgeDocument> queryResults(String extraWhere, UUID indexVersionId, Object... args) {
        String sql = """
            SELECT pr.id, pr.media_asset_id, pr.result_version, pr.status AS result_status,
                   pr.text_content, pr.content_json::text AS content_json_text,
                   ma.archive_record_id, ma.original_filename, ma.visibility AS media_visibility,
                   ar.organization_id, ar.collection_id, ar.category_id, ar.title, ar.visibility,
                   ar.status AS record_status, COALESCE(l.code, 'en') AS language_code
            FROM processing_results pr
            JOIN media_assets ma ON ma.id = pr.media_asset_id
            JOIN archive_records ar ON ar.id = ma.archive_record_id
            LEFT JOIN languages l ON l.id = ar.primary_language_id
            WHERE pr.result_type IN ('PDF_OCR', 'DOCUMENT_TEXT', 'OCR')
            """ + extraWhere;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            UUID resultId = UUID.fromString(rs.getString("id"));
            UUID recordId = UUID.fromString(rs.getString("archive_record_id"));
            String rawContent = extractPageStructuredText(rs.getString("content_json_text"), rs.getString("text_content"));
            boolean approved = "APPROVED".equalsIgnoreCase(rs.getString("result_status"))
                && "PUBLISHED".equalsIgnoreCase(rs.getString("record_status"));
            String effectiveStatus = approved ? "PUBLISHED" : rs.getString("result_status");
            String effectiveVisibility = "RESTRICTED".equalsIgnoreCase(rs.getString("media_visibility"))
                ? "RESTRICTED"
                : rs.getString("visibility");

            String title = Objects.toString(rs.getString("title"), rs.getString("original_filename"));
            String normalized = normalizer.normalize(rawContent);
            Map<String, Object> metadata = Map.of(
                "mediaAssetId", rs.getString("media_asset_id"),
                "originalFilename", Objects.toString(rs.getString("original_filename"), "")
            );

            return new KnowledgeDocument(
                null,
                indexVersionId,
                KnowledgeSourceType.PDF_DOCUMENT,
                resultId,
                rs.getInt("result_version"),
                recordId,
                UUID.fromString(rs.getString("collection_id")),
                UUID.fromString(rs.getString("organization_id")),
                rs.getString("category_id") != null ? UUID.fromString(rs.getString("category_id")) : null,
                rs.getString("language_code"),
                title,
                normalizer.normalize(title),
                rawContent,
                normalized,
                normalizer.sha256(normalized),
                normalizer.version(),
                effectiveVisibility,
                effectiveStatus,
                KnowledgeDocument.EligibilityStatus.ELIGIBLE,
                provenanceLookup.loadForRecord(recordId),
                metadata,
                Instant.now(),
                Instant.now()
            );
        }, args);
    }

    private String extractPageStructuredText(String contentJson, String fallbackText) {
        if (contentJson != null && !contentJson.isBlank()) {
            try {
                Map<String, Object> parsed = objectMapper.readValue(contentJson, new TypeReference<>() {});
                Object pagesObj = parsed.get("pages");
                if (pagesObj instanceof List<?> pages && !pages.isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    int idx = 1;
                    for (Object item : pages) {
                        if (item instanceof Map<?, ?> pageMap) {
                            Object pageNum = pageMap.get("pageNumber");
                            int num = pageNum instanceof Number n ? n.intValue() : idx;
                            String txt = Objects.toString(pageMap.get("text"), "").trim();
                            if (!txt.isEmpty()) {
                                if (sb.length() > 0) sb.append("\n");
                                sb.append("[Page ").append(num).append("]\n").append(txt);
                            }
                        }
                        idx++;
                    }
                    if (sb.length() > 0) {
                        return sb.toString();
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return Objects.toString(fallbackText, "");
    }
}
