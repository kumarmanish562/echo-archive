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
public class ArchiveDescriptionSourceAdapter implements KnowledgeSourceAdapter {

    private final JdbcTemplate jdbcTemplate;
    private final TextNormalizer normalizer;
    private final ProvenanceLookupHelper provenanceLookup;

    public ArchiveDescriptionSourceAdapter(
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
        return KnowledgeSourceType.ARCHIVE_DESCRIPTION;
    }

    @Override
    public Optional<KnowledgeDocument> extractById(UUID sourceId, UUID indexVersionId) {
        return queryRecords("WHERE ar.id = ?", indexVersionId, sourceId).stream().findFirst();
    }

    @Override
    public List<KnowledgeDocument> extractByArchiveRecord(UUID archiveRecordId, UUID indexVersionId) {
        return queryRecords("WHERE ar.id = ?", indexVersionId, archiveRecordId);
    }

    @Override
    public List<KnowledgeDocument> extractAllCandidates(UUID organizationId, UUID indexVersionId) {
        if (organizationId != null) {
            return queryRecords("WHERE ar.organization_id = ?", indexVersionId, organizationId);
        }
        return queryRecords("", indexVersionId);
    }

    private List<KnowledgeDocument> queryRecords(String whereClause, UUID indexVersionId, Object... args) {
        String sql = """
            SELECT ar.id, ar.organization_id, ar.collection_id, ar.category_id, ar.title,
                   ar.description, ar.region, ar.creator, ar.visibility, ar.status, ar.version_number,
                   COALESCE(l.code, 'en') AS language_code,
                   ac.name AS category_name,
                   col.name AS collection_name
            FROM archive_records ar
            LEFT JOIN languages l ON l.id = ar.primary_language_id
            LEFT JOIN archive_categories ac ON ac.id = ar.category_id
            LEFT JOIN collections col ON col.id = ar.collection_id
            """ + whereClause;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            UUID recordId = UUID.fromString(rs.getString("id"));
            String title = Objects.toString(rs.getString("title"), "");
            String desc = Objects.toString(rs.getString("description"), "");
            String region = rs.getString("region");
            String creator = rs.getString("creator");

            StringBuilder rawBuilder = new StringBuilder();
            if (!title.isBlank()) rawBuilder.append(title);
            if (!desc.isBlank()) {
                if (rawBuilder.length() > 0) rawBuilder.append("\n\n");
                rawBuilder.append(desc);
            }
            if (region != null && !region.isBlank()) {
                rawBuilder.append("\n\nRegion: ").append(region);
            }
            if (creator != null && !creator.isBlank()) {
                rawBuilder.append("\n\nCreator: ").append(creator);
            }
            String raw = rawBuilder.toString();
            String normalizedTitle = normalizer.normalize(title);
            String normalizedContent = normalizer.normalize(raw);

            Map<String, Object> metadata = new LinkedHashMap<>();
            if (region != null) metadata.put("region", region);
            if (creator != null) metadata.put("creator", creator);
            if (rs.getString("category_name") != null) metadata.put("categoryName", rs.getString("category_name"));
            if (rs.getString("collection_name") != null) metadata.put("collectionName", rs.getString("collection_name"));

            return new KnowledgeDocument(
                null,
                indexVersionId,
                KnowledgeSourceType.ARCHIVE_DESCRIPTION,
                recordId,
                rs.getInt("version_number"),
                recordId,
                UUID.fromString(rs.getString("collection_id")),
                UUID.fromString(rs.getString("organization_id")),
                rs.getString("category_id") != null ? UUID.fromString(rs.getString("category_id")) : null,
                rs.getString("language_code"),
                title,
                normalizedTitle,
                raw,
                normalizedContent,
                normalizer.sha256(normalizedContent),
                normalizer.version(),
                rs.getString("visibility"),
                rs.getString("status"),
                KnowledgeDocument.EligibilityStatus.ELIGIBLE,
                provenanceLookup.loadForRecord(recordId),
                metadata,
                Instant.now(),
                Instant.now()
            );
        }, args);
    }
}
