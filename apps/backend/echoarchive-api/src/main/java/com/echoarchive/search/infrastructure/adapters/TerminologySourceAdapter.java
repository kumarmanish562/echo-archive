package com.echoarchive.search.infrastructure.adapters;

import com.echoarchive.search.domain.model.KnowledgeDocument;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.model.ProvenanceSummary;
import com.echoarchive.search.domain.port.KnowledgeSourceAdapter;
import com.echoarchive.search.domain.port.TextNormalizer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;

@Component
public class TerminologySourceAdapter implements KnowledgeSourceAdapter {

    private final JdbcTemplate jdbcTemplate;
    private final TextNormalizer normalizer;

    public TerminologySourceAdapter(JdbcTemplate jdbcTemplate, TextNormalizer normalizer) {
        this.jdbcTemplate = jdbcTemplate;
        this.normalizer = normalizer;
    }

    @Override
    public KnowledgeSourceType sourceType() {
        return KnowledgeSourceType.TERMINOLOGY_ENTRY;
    }

    @Override
    public Optional<KnowledgeDocument> extractById(UUID sourceId, UUID indexVersionId) {
        return queryTerms("WHERE te.id = ?", indexVersionId, sourceId).stream().findFirst();
    }

    @Override
    public List<KnowledgeDocument> extractByArchiveRecord(UUID archiveRecordId, UUID indexVersionId) {
        return List.of();
    }

    @Override
    public List<KnowledgeDocument> extractAllCandidates(UUID organizationId, UUID indexVersionId) {
        if (organizationId != null) {
            return queryTerms("WHERE te.organization_id = ?", indexVersionId, organizationId);
        }
        return queryTerms("", indexVersionId);
    }

    private List<KnowledgeDocument> queryTerms(String whereClause, UUID indexVersionId, Object... args) {
        String sql = """
            SELECT te.id, te.organization_id, te.canonical_term, te.transliteration,
                   te.definition, te.cultural_context, te.usage_notes, te.status,
                   COALESCE(l.code, 'en') AS language_code
            FROM terminology_entries te
            LEFT JOIN languages l ON l.id = te.language_id
            """ + whereClause;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            UUID termId = UUID.fromString(rs.getString("id"));
            String term = Objects.toString(rs.getString("canonical_term"), "");
            StringBuilder raw = new StringBuilder(term);
            appendField(raw, "Transliteration", rs.getString("transliteration"));
            appendField(raw, "Definition", rs.getString("definition"));
            appendField(raw, "Cultural context", rs.getString("cultural_context"));
            appendField(raw, "Usage notes", rs.getString("usage_notes"));

            String rawContent = raw.toString();
            String normalized = normalizer.normalize(rawContent);
            return new KnowledgeDocument(
                null,
                indexVersionId,
                KnowledgeSourceType.TERMINOLOGY_ENTRY,
                termId,
                1,
                null,
                null,
                UUID.fromString(rs.getString("organization_id")),
                null,
                rs.getString("language_code"),
                term,
                normalizer.normalize(term),
                rawContent,
                normalized,
                normalizer.sha256(normalized),
                normalizer.version(),
                "ORGANIZATION",
                rs.getString("status"),
                KnowledgeDocument.EligibilityStatus.ELIGIBLE,
                ProvenanceSummary.empty(),
                Map.of("termId", termId.toString()),
                Instant.now(),
                Instant.now()
            );
        }, args);
    }

    private void appendField(StringBuilder sb, String label, String val) {
        if (val != null && !val.isBlank()) {
            sb.append("\n").append(label).append(": ").append(val.trim());
        }
    }
}
