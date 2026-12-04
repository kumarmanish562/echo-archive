package com.echoarchive.search.infrastructure.persistence;

import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.model.SearchSourcePolicy;
import com.echoarchive.search.domain.repository.SearchSourcePolicyRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcSearchSourcePolicyRepository implements SearchSourcePolicyRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcSearchSourcePolicyRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public SearchSourcePolicy saveOrUpdate(SearchSourcePolicy policy) {
        UUID id = policy.id() != null ? policy.id() : UUID.randomUUID();
        jdbcTemplate.update(
            """
            INSERT INTO search_source_policies (
                id, source_type, source_id, organization_id, archive_record_id, collection_id,
                ai_indexing_allowed, public_search_allowed, cultural_sensitivity, restriction_reason,
                updated_by, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
            ON CONFLICT (source_type, source_id)
            DO UPDATE SET
                ai_indexing_allowed = EXCLUDED.ai_indexing_allowed,
                public_search_allowed = EXCLUDED.public_search_allowed,
                cultural_sensitivity = EXCLUDED.cultural_sensitivity,
                restriction_reason = EXCLUDED.restriction_reason,
                updated_by = EXCLUDED.updated_by,
                updated_at = NOW()
            """,
            id,
            policy.sourceType().name(),
            policy.sourceId(),
            policy.organizationId(),
            policy.archiveRecordId(),
            policy.collectionId(),
            policy.aiIndexingAllowed(),
            policy.publicSearchAllowed(),
            policy.culturalSensitivity().name(),
            policy.restrictionReason(),
            policy.updatedBy()
        );
        return findBySource(policy.sourceType(), policy.sourceId()).orElseThrow();
    }

    @Override
    public Optional<SearchSourcePolicy> findBySource(KnowledgeSourceType sourceType, UUID sourceId) {
        return jdbcTemplate.query(
            "SELECT * FROM search_source_policies WHERE source_type = ? AND source_id = ?",
            mapper(),
            sourceType.name(),
            sourceId
        ).stream().findFirst();
    }

    @Override
    public List<SearchSourcePolicy> findByOrganization(UUID organizationId) {
        return jdbcTemplate.query(
            "SELECT * FROM search_source_policies WHERE organization_id = ? ORDER BY updated_at DESC",
            mapper(),
            organizationId
        );
    }

    private RowMapper<SearchSourcePolicy> mapper() {
        return (rs, rowNum) -> new SearchSourcePolicy(
            UUID.fromString(rs.getString("id")),
            KnowledgeSourceType.valueOf(rs.getString("source_type")),
            UUID.fromString(rs.getString("source_id")),
            UUID.fromString(rs.getString("organization_id")),
            toUuid(rs.getString("archive_record_id")),
            toUuid(rs.getString("collection_id")),
            rs.getBoolean("ai_indexing_allowed"),
            rs.getBoolean("public_search_allowed"),
            SearchSourcePolicy.CulturalSensitivity.valueOf(rs.getString("cultural_sensitivity")),
            rs.getString("restriction_reason"),
            toUuid(rs.getString("updated_by")),
            rs.getTimestamp("created_at").toInstant(),
            rs.getTimestamp("updated_at").toInstant()
        );
    }

    private UUID toUuid(String raw) {
        return raw != null ? UUID.fromString(raw) : null;
    }
}
