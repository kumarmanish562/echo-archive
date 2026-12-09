package com.echoarchive.discoveryintelligence.infrastructure.persistence;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.*;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

@Repository
public class JdbcDiscoveryIntelligenceRepository implements DiscoveryIntelligenceRepository {

    private static final String BASE_RECORD_SELECT = """
        SELECT ar.id AS archive_record_id,
               ar.collection_id,
               ar.organization_id,
               ar.category_id,
               ac.name AS category_name,
               ar.title,
               ar.description,
               l.code AS original_language,
               l.script AS original_script,
               NULL::VARCHAR AS dialect,
               ar.region,
               ar.historical_period_id,
               hp.name AS historical_period_name,
               ar.visibility,
               ar.status,
               COALESCE(
                   (SELECT BOOL_AND(ssp.ai_indexing_allowed)
                    FROM search_source_policies ssp
                    WHERE ssp.archive_record_id = ar.id),
                   TRUE
               ) AS ai_indexing_allowed,
               ar.updated_at
        FROM archive_records ar
        LEFT JOIN archive_categories ac ON ac.id = ar.category_id
        LEFT JOIN languages l ON l.id = ar.primary_language_id
        LEFT JOIN historical_periods hp ON hp.id = ar.historical_period_id
        """;

    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbc;
    private final ObjectMapper objectMapper;

    public JdbcDiscoveryIntelligenceRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedJdbc = new NamedParameterJdbcTemplate(jdbcTemplate);
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<ArchiveCandidateMetadata> findArchiveRecordMetadata(UUID recordId) {
        if (recordId == null) {
            return Optional.empty();
        }
        List<ArchiveCandidateMetadata> rows = jdbcTemplate.query(
            BASE_RECORD_SELECT + " WHERE ar.id = ?",
            this::mapArchiveCandidate,
            recordId
        );
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    @Override
    public Map<UUID, ArchiveCandidateMetadata> findArchiveRecordMetadataByIds(List<UUID> recordIds) {
        if (recordIds == null || recordIds.isEmpty()) {
            return Map.of();
        }
        List<ArchiveCandidateMetadata> rows = namedJdbc.query(
            BASE_RECORD_SELECT + " WHERE ar.id IN (:ids)",
            new MapSqlParameterSource("ids", recordIds),
            this::mapArchiveCandidate
        );
        Map<UUID, ArchiveCandidateMetadata> result = new LinkedHashMap<>();
        for (ArchiveCandidateMetadata meta : rows) {
            result.put(meta.archiveRecordId(), meta);
        }
        return result;
    }

    @Override
    public List<ArchiveCandidateMetadata> findRelatedByLanguage(List<String> languageCodes, UUID excludeRecordId, int limit) {
        if (languageCodes == null || languageCodes.isEmpty()) {
            return List.of();
        }
        MapSqlParameterSource params = new MapSqlParameterSource()
            .addValue("langs", languageCodes)
            .addValue("excludeId", excludeRecordId)
            .addValue("lim", limit);
        return namedJdbc.query(
            BASE_RECORD_SELECT + """
                WHERE l.code IN (:langs)
                  AND ar.status NOT IN ('REJECTED', 'ARCHIVED')
                  AND (:excludeId IS NULL OR ar.id <> CAST(:excludeId AS UUID))
                ORDER BY ar.updated_at DESC
                LIMIT :lim
                """,
            params,
            this::mapArchiveCandidate
        );
    }

    @Override
    public List<ArchiveCandidateMetadata> findRelatedByRegions(List<String> regions, UUID excludeRecordId, int limit) {
        if (regions == null || regions.isEmpty()) {
            return List.of();
        }
        MapSqlParameterSource params = new MapSqlParameterSource()
            .addValue("regions", regions.stream().map(String::toLowerCase).toList())
            .addValue("excludeId", excludeRecordId)
            .addValue("lim", limit);
        return namedJdbc.query(
            BASE_RECORD_SELECT + """
                WHERE LOWER(COALESCE(ar.region, '')) IN (:regions)
                  AND ar.status NOT IN ('REJECTED', 'ARCHIVED')
                  AND (:excludeId IS NULL OR ar.id <> CAST(:excludeId AS UUID))
                ORDER BY ar.updated_at DESC
                LIMIT :lim
                """,
            params,
            this::mapArchiveCandidate
        );
    }

    @Override
    public List<ArchiveCandidateMetadata> findRelatedByHistoricalPeriods(List<UUID> historicalPeriodIds, UUID excludeRecordId, int limit) {
        if (historicalPeriodIds == null || historicalPeriodIds.isEmpty()) {
            return List.of();
        }
        MapSqlParameterSource params = new MapSqlParameterSource()
            .addValue("periodIds", historicalPeriodIds)
            .addValue("excludeId", excludeRecordId)
            .addValue("lim", limit);
        return namedJdbc.query(
            BASE_RECORD_SELECT + """
                WHERE ar.historical_period_id IN (:periodIds)
                  AND ar.status NOT IN ('REJECTED', 'ARCHIVED')
                  AND (:excludeId IS NULL OR ar.id <> CAST(:excludeId AS UUID))
                ORDER BY ar.updated_at DESC
                LIMIT :lim
                """,
            params,
            this::mapArchiveCandidate
        );
    }

    @Override
    public List<ArchiveCandidateMetadata> findRelatedByCategories(List<UUID> categoryIds, UUID excludeRecordId, int limit) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return List.of();
        }
        MapSqlParameterSource params = new MapSqlParameterSource()
            .addValue("catIds", categoryIds)
            .addValue("excludeId", excludeRecordId)
            .addValue("lim", limit);
        return namedJdbc.query(
            BASE_RECORD_SELECT + """
                WHERE ar.category_id IN (:catIds)
                  AND ar.status NOT IN ('REJECTED', 'ARCHIVED')
                  AND (:excludeId IS NULL OR ar.id <> CAST(:excludeId AS UUID))
                ORDER BY ar.updated_at DESC
                LIMIT :lim
                """,
            params,
            this::mapArchiveCandidate
        );
    }

    @Override
    public List<ArchiveCandidateMetadata> findRecentlyPublishedPublic(int limit) {
        return jdbcTemplate.query(
            BASE_RECORD_SELECT + """
                WHERE ar.visibility = 'PUBLIC'
                  AND ar.status = 'PUBLISHED'
                ORDER BY ar.updated_at DESC
                LIMIT ?
                """,
            this::mapArchiveCandidate,
            limit
        );
    }

    @Override
    public Optional<DiscoveryProfile> findDiscoveryProfile(UUID userId) {
        if (userId == null) {
            return Optional.empty();
        }
        List<DiscoveryProfile> rows = jdbcTemplate.query(
            """
            SELECT user_id, preferred_languages, preferred_regions, cultural_categories,
                   historical_period_ids, interests, preferred_discovery_mode,
                   personalization_enabled, tracking_enabled, updated_at
            FROM discovery_profiles
            WHERE user_id = ?
            """,
            (rs, rowNum) -> new DiscoveryProfile(
                rs.getObject("user_id", UUID.class),
                readStringList(rs.getString("preferred_languages")),
                readStringList(rs.getString("preferred_regions")),
                readStringList(rs.getString("cultural_categories")),
                readUuidList(rs.getString("historical_period_ids")),
                readStringList(rs.getString("interests")),
                rs.getString("preferred_discovery_mode"),
                rs.getBoolean("personalization_enabled"),
                rs.getBoolean("tracking_enabled"),
                toInstant(rs.getTimestamp("updated_at"))
            ),
            userId
        );
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    @Override
    public DiscoveryProfile saveDiscoveryProfile(DiscoveryProfile profile) {
        jdbcTemplate.update(
            """
            INSERT INTO discovery_profiles (
                user_id, preferred_languages, preferred_regions, cultural_categories,
                historical_period_ids, interests, preferred_discovery_mode,
                personalization_enabled, tracking_enabled, updated_at
            ) VALUES (?, CAST(? AS JSONB), CAST(? AS JSONB), CAST(? AS JSONB), CAST(? AS JSONB), CAST(? AS JSONB), ?, ?, ?, NOW())
            ON CONFLICT (user_id) DO UPDATE SET
                preferred_languages = EXCLUDED.preferred_languages,
                preferred_regions = EXCLUDED.preferred_regions,
                cultural_categories = EXCLUDED.cultural_categories,
                historical_period_ids = EXCLUDED.historical_period_ids,
                interests = EXCLUDED.interests,
                preferred_discovery_mode = EXCLUDED.preferred_discovery_mode,
                personalization_enabled = EXCLUDED.personalization_enabled,
                tracking_enabled = EXCLUDED.tracking_enabled,
                updated_at = NOW()
            """,
            profile.userId(),
            toJson(profile.preferredLanguages()),
            toJson(profile.preferredRegions()),
            toJson(profile.culturalCategories()),
            toJson(profile.historicalPeriodIds()),
            toJson(profile.interests()),
            profile.preferredDiscoveryMode(),
            profile.personalizationEnabled(),
            profile.trackingEnabled()
        );
        return findDiscoveryProfile(profile.userId()).orElse(profile);
    }

    @Override
    public void deleteDiscoveryProfile(UUID userId) {
        jdbcTemplate.update("DELETE FROM discovery_profile_interests WHERE user_id = ?", userId);
        jdbcTemplate.update("DELETE FROM discovery_profiles WHERE user_id = ?", userId);
    }

    @Override
    public RankingWeights findActiveRankingWeights() {
        List<RankingWeights> rows = jdbcTemplate.query(
            """
            SELECT config_name, semantic_weight, relationship_weight, language_weight,
                   period_weight, category_weight, geographic_weight, max_same_collection, enabled
            FROM recommendation_model_configs
            WHERE enabled = TRUE
            ORDER BY updated_at DESC
            LIMIT 1
            """,
            (rs, rowNum) -> new RankingWeights(
                rs.getString("config_name"),
                rs.getDouble("semantic_weight"),
                rs.getDouble("relationship_weight"),
                rs.getDouble("language_weight"),
                rs.getDouble("period_weight"),
                rs.getDouble("category_weight"),
                rs.getDouble("geographic_weight"),
                rs.getInt("max_same_collection"),
                rs.getBoolean("enabled")
            )
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    @Override
    public RankingWeights saveRankingWeights(RankingWeights weights, UUID updatedBy) {
        String name = weights.configName() != null && !weights.configName().isBlank()
            ? weights.configName()
            : "default-v1";
        jdbcTemplate.update(
            """
            INSERT INTO recommendation_model_configs (
                config_name, semantic_weight, relationship_weight, language_weight,
                period_weight, category_weight, geographic_weight, max_same_collection,
                enabled, updated_by, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())
            ON CONFLICT (config_name) DO UPDATE SET
                semantic_weight = EXCLUDED.semantic_weight,
                relationship_weight = EXCLUDED.relationship_weight,
                language_weight = EXCLUDED.language_weight,
                period_weight = EXCLUDED.period_weight,
                category_weight = EXCLUDED.category_weight,
                geographic_weight = EXCLUDED.geographic_weight,
                max_same_collection = EXCLUDED.max_same_collection,
                enabled = EXCLUDED.enabled,
                updated_by = EXCLUDED.updated_by,
                updated_at = NOW()
            """,
            name,
            weights.semanticWeight(),
            weights.relationshipWeight(),
            weights.languageWeight(),
            weights.periodWeight(),
            weights.categoryWeight(),
            weights.geographicWeight(),
            weights.maxSameCollection(),
            weights.enabled(),
            updatedBy
        );
        return weights;
    }

    @Override
    public List<KnowledgeRelationship> findRelationshipsForRecord(UUID recordId, boolean activeOnly) {
        String sql = """
            SELECT id, source_record_id, target_record_id, source_entity_id, target_entity_id,
                   source_entity_type, target_entity_type, relationship_type, description,
                   status, proposal_origin, confidence, evidence_assessment, organization_id,
                   created_by, reviewed_by, reviewed_at, review_notes, created_at, updated_at
            FROM cultural_relationships
            WHERE (source_record_id = ? OR target_record_id = ?)
            """ + (activeOnly ? " AND status IN ('APPROVED', 'ACTIVE') " : "") + " ORDER BY created_at DESC";
        List<KnowledgeRelationship> rels = jdbcTemplate.query(sql, this::mapRelationshipRow, recordId, recordId);
        return attachEvidence(rels);
    }

    @Override
    public Optional<KnowledgeRelationship> findRelationshipById(UUID relationshipId) {
        List<KnowledgeRelationship> rels = jdbcTemplate.query(
            """
            SELECT id, source_record_id, target_record_id, source_entity_id, target_entity_id,
                   source_entity_type, target_entity_type, relationship_type, description,
                   status, proposal_origin, confidence, evidence_assessment, organization_id,
                   created_by, reviewed_by, reviewed_at, review_notes, created_at, updated_at
            FROM cultural_relationships
            WHERE id = ?
            """,
            this::mapRelationshipRow,
            relationshipId
        );
        if (rels.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(attachEvidence(rels).get(0));
    }

    @Override
    public List<KnowledgeRelationship> findRelationshipsByStatus(RelationshipStatus status, int limit) {
        List<KnowledgeRelationship> rels = jdbcTemplate.query(
            """
            SELECT id, source_record_id, target_record_id, source_entity_id, target_entity_id,
                   source_entity_type, target_entity_type, relationship_type, description,
                   status, proposal_origin, confidence, evidence_assessment, organization_id,
                   created_by, reviewed_by, reviewed_at, review_notes, created_at, updated_at
            FROM cultural_relationships
            WHERE status = ?
            ORDER BY created_at DESC
            LIMIT ?
            """,
            this::mapRelationshipRow,
            status.name(),
            limit
        );
        return attachEvidence(rels);
    }

    @Override
    public KnowledgeRelationship saveRelationship(KnowledgeRelationship rel) {
        jdbcTemplate.update(
            """
            INSERT INTO cultural_relationships (
                id, source_record_id, target_record_id, source_entity_id, target_entity_id,
                source_entity_type, target_entity_type, relationship_type, description,
                status, proposal_origin, confidence, evidence_assessment, organization_id,
                created_by, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
            """,
            rel.id(),
            rel.sourceRecordId(),
            rel.targetRecordId(),
            rel.sourceEntityId(),
            rel.targetEntityId(),
            rel.sourceEntityType().name(),
            rel.targetEntityType().name(),
            rel.relationshipType().name(),
            rel.description(),
            rel.status().name(),
            rel.proposalOrigin().name(),
            rel.confidence(),
            rel.evidenceAssessment(),
            rel.organizationId(),
            rel.createdBy()
        );
        for (RelationshipEvidence ev : rel.evidence()) {
            jdbcTemplate.update(
                """
                INSERT INTO cultural_relationship_evidence (
                    id, relationship_id, source_record_id, knowledge_document_id,
                    knowledge_chunk_id, source_reference, excerpt, added_by, created_at
                ) VALUES (?, ?, ?, ?, ?, CAST(? AS JSONB), ?, ?, NOW())
                """,
                ev.id(),
                rel.id(),
                ev.sourceRecordId(),
                ev.knowledgeDocumentId(),
                ev.knowledgeChunkId(),
                toJson(ev.sourceReference()),
                ev.excerpt(),
                ev.addedBy()
            );
        }
        return findRelationshipById(rel.id()).orElse(rel);
    }

    @Override
    public KnowledgeRelationship updateRelationshipStatus(
        UUID relationshipId,
        RelationshipStatus previousStatus,
        RelationshipStatus newStatus,
        UUID reviewerId,
        String reviewNotes
    ) {
        jdbcTemplate.update(
            """
            UPDATE cultural_relationships
            SET status = ?, reviewed_by = ?, reviewed_at = NOW(), review_notes = ?, updated_at = NOW()
            WHERE id = ?
            """,
            newStatus.name(),
            reviewerId,
            reviewNotes,
            relationshipId
        );
        jdbcTemplate.update(
            """
            INSERT INTO relationship_review_history (
                id, relationship_id, previous_status, new_status, reviewer_id, review_notes, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, NOW())
            """,
            UUID.randomUUID(),
            relationshipId,
            previousStatus != null ? previousStatus.name() : null,
            newStatus.name(),
            reviewerId,
            reviewNotes
        );
        return findRelationshipById(relationshipId).orElseThrow();
    }

    @Override
    public List<RelationshipReviewEntry> findRelationshipReviewHistory(UUID relationshipId) {
        return jdbcTemplate.query(
            """
            SELECT id, relationship_id, previous_status, new_status, reviewer_id, review_notes, created_at
            FROM relationship_review_history
            WHERE relationship_id = ?
            ORDER BY created_at DESC
            """,
            (rs, rowNum) -> new RelationshipReviewEntry(
                rs.getObject("id", UUID.class),
                rs.getObject("relationship_id", UUID.class),
                rs.getString("previous_status") != null ? RelationshipStatus.valueOf(rs.getString("previous_status")) : null,
                RelationshipStatus.valueOf(rs.getString("new_status")),
                rs.getObject("reviewer_id", UUID.class),
                rs.getString("review_notes"),
                toInstant(rs.getTimestamp("created_at"))
            ),
            relationshipId
        );
    }

    @Override
    public CulturalEntity saveCulturalEntity(CulturalEntity entity) {
        jdbcTemplate.update(
            """
            INSERT INTO cultural_entities (
                id, entity_type, canonical_table, canonical_id, display_name,
                language_code, dialect, organization_id, metadata, created_by, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS JSONB), ?, NOW(), NOW())
            ON CONFLICT (id) DO UPDATE SET
                display_name = EXCLUDED.display_name,
                metadata = EXCLUDED.metadata,
                updated_at = NOW()
            """,
            entity.id(),
            entity.entityType().name(),
            entity.canonicalTable(),
            entity.canonicalId(),
            entity.displayName(),
            entity.languageCode(),
            entity.dialect(),
            entity.organizationId(),
            toJson(entity.metadata()),
            entity.createdBy()
        );
        return entity;
    }

    @Override
    public Optional<CulturalEntity> findCulturalEntityById(UUID id) {
        List<CulturalEntity> rows = jdbcTemplate.query(
            """
            SELECT id, entity_type, canonical_table, canonical_id, display_name,
                   language_code, dialect, organization_id, metadata, created_by, created_at, updated_at
            FROM cultural_entities
            WHERE id = ?
            """,
            (rs, rowNum) -> new CulturalEntity(
                rs.getObject("id", UUID.class),
                EntityType.valueOf(rs.getString("entity_type")),
                rs.getString("canonical_table"),
                rs.getObject("canonical_id", UUID.class),
                rs.getString("display_name"),
                rs.getString("language_code"),
                rs.getString("dialect"),
                rs.getObject("organization_id", UUID.class),
                readMap(rs.getString("metadata")),
                rs.getObject("created_by", UUID.class),
                toInstant(rs.getTimestamp("created_at")),
                toInstant(rs.getTimestamp("updated_at"))
            ),
            id
        );
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    @Override
    public void saveRecommendationRun(
        UUID runId,
        UUID userId,
        UUID contextRecordId,
        RecommendationCategory category,
        String configName,
        int candidateCount,
        int returnedCount,
        long latencyMs,
        boolean personalized,
        List<Recommendation> items
    ) {
        jdbcTemplate.update(
            """
            INSERT INTO recommendation_runs (
                id, user_id, context_record_id, recommendation_category, config_name,
                candidate_count, returned_count, latency_ms, personalized, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())
            """,
            runId, userId, contextRecordId, category.name(), configName,
            candidateCount, returnedCount, latencyMs, personalized
        );

        int pos = 1;
        for (Recommendation rec : items) {
            jdbcTemplate.update(
                """
                INSERT INTO recommendation_items (
                    id, run_id, archive_record_id, rank_position, score,
                    recommendation_category, reasons, evidence, created_at
                ) VALUES (?, ?, ?, ?, ?, ?, CAST(? AS JSONB), CAST(? AS JSONB), NOW())
                """,
                rec.itemId(),
                runId,
                rec.archiveRecordId(),
                pos++,
                rec.score(),
                rec.recommendationType().name(),
                toJson(rec.reasons()),
                toJson(rec.evidence())
            );
        }
    }

    @Override
    public RecommendationFeedback saveFeedback(RecommendationFeedback feedback) {
        jdbcTemplate.update(
            """
            INSERT INTO recommendation_feedback (
                id, recommendation_item_id, user_id, archive_record_id,
                recommendation_category, feedback_type, comment, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, NOW())
            """,
            feedback.id(),
            feedback.recommendationItemId(),
            feedback.userId(),
            feedback.archiveRecordId(),
            feedback.recommendationCategory().name(),
            feedback.feedbackType().name(),
            feedback.comment()
        );
        return feedback;
    }

    @Override
    public DiscoveryIntelligenceMetrics getMetrics() {
        Long totalRuns = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM recommendation_runs", Long.class);
        Long totalFeedback = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM recommendation_feedback", Long.class);
        Map<FeedbackType, Long> breakdown = new EnumMap<>(FeedbackType.class);
        jdbcTemplate.query(
            "SELECT feedback_type, COUNT(*) AS cnt FROM recommendation_feedback GROUP BY feedback_type",
            rs -> {
                breakdown.put(FeedbackType.valueOf(rs.getString("feedback_type")), rs.getLong("cnt"));
            }
        );
        long relevant = breakdown.getOrDefault(FeedbackType.RELEVANT, 0L)
            + breakdown.getOrDefault(FeedbackType.PARTIALLY_RELEVANT, 0L);
        double ratio = totalFeedback != null && totalFeedback > 0
            ? Math.round(((double) relevant / totalFeedback) * 10000.0) / 10000.0
            : 0.0;
        Long activeRels = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM cultural_relationships WHERE status IN ('APPROVED', 'ACTIVE')", Long.class
        );
        Long pendingRels = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM cultural_relationships WHERE status IN ('PROPOSED', 'UNDER_REVIEW', 'NEEDS_EVIDENCE')", Long.class
        );
        return new DiscoveryIntelligenceMetrics(
            totalRuns != null ? totalRuns : 0L,
            totalFeedback != null ? totalFeedback : 0L,
            breakdown,
            ratio,
            activeRels != null ? activeRels : 0L,
            pendingRels != null ? pendingRels : 0L
        );
    }

    @Override
    public ResearchPathway saveResearchPathway(ResearchPathway pathway) {
        jdbcTemplate.update(
            """
            INSERT INTO research_pathways (
                id, owner_user_id, organization_id, title, description,
                root_record_id, visibility, filters, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, CAST(? AS JSONB), NOW(), NOW())
            """,
            pathway.id(),
            pathway.ownerUserId(),
            pathway.organizationId(),
            pathway.title(),
            pathway.description(),
            pathway.rootRecordId(),
            pathway.visibility().name(),
            toJson(pathway.filters())
        );
        for (PathwayNode node : pathway.nodes()) {
            jdbcTemplate.update(
                """
                INSERT INTO research_pathway_nodes (
                    id, pathway_id, archive_record_id, entity_id, step_order, note, created_at
                ) VALUES (?, ?, ?, ?, ?, ?, NOW())
                """,
                node.id(),
                pathway.id(),
                node.archiveRecordId(),
                node.entityId(),
                node.stepOrder(),
                node.note()
            );
        }
        for (PathwayEdge edge : pathway.edges()) {
            jdbcTemplate.update(
                """
                INSERT INTO research_pathway_edges (
                    id, pathway_id, source_node_id, target_node_id, relationship_id,
                    relationship_type, evidence_references, created_at
                ) VALUES (?, ?, ?, ?, ?, ?, CAST(? AS JSONB), NOW())
                """,
                edge.id(),
                pathway.id(),
                edge.sourceNodeId(),
                edge.targetNodeId(),
                edge.relationshipId(),
                edge.relationshipType().name(),
                toJson(edge.evidenceReferences())
            );
        }
        return findResearchPathwayById(pathway.id()).orElse(pathway);
    }

    @Override
    public Optional<ResearchPathway> findResearchPathwayById(UUID pathwayId) {
        List<ResearchPathway> headers = jdbcTemplate.query(
            """
            SELECT id, owner_user_id, organization_id, title, description,
                   root_record_id, visibility, filters, created_at, updated_at
            FROM research_pathways
            WHERE id = ?
            """,
            (rs, rowNum) -> new ResearchPathway(
                rs.getObject("id", UUID.class),
                rs.getObject("owner_user_id", UUID.class),
                rs.getObject("organization_id", UUID.class),
                rs.getString("title"),
                rs.getString("description"),
                rs.getObject("root_record_id", UUID.class),
                PathwayVisibility.valueOf(rs.getString("visibility")),
                readMap(rs.getString("filters")),
                List.of(),
                List.of(),
                toInstant(rs.getTimestamp("created_at")),
                toInstant(rs.getTimestamp("updated_at"))
            ),
            pathwayId
        );
        if (headers.isEmpty()) {
            return Optional.empty();
        }
        ResearchPathway header = headers.get(0);
        List<PathwayNode> nodes = jdbcTemplate.query(
            """
            SELECT n.id, n.archive_record_id, n.entity_id, ar.title, l.code AS original_language,
                   ar.region, hp.name AS historical_period_name, n.step_order, n.note
            FROM research_pathway_nodes n
            JOIN archive_records ar ON ar.id = n.archive_record_id
            LEFT JOIN languages l ON l.id = ar.primary_language_id
            LEFT JOIN historical_periods hp ON hp.id = ar.historical_period_id
            WHERE n.pathway_id = ?
            ORDER BY n.step_order ASC
            """,
            (rs, rowNum) -> new PathwayNode(
                rs.getObject("id", UUID.class),
                rs.getObject("archive_record_id", UUID.class),
                rs.getObject("entity_id", UUID.class),
                rs.getString("title"),
                rs.getString("original_language"),
                rs.getString("region"),
                rs.getString("historical_period_name"),
                rs.getInt("step_order"),
                rs.getString("note")
            ),
            pathwayId
        );
        List<PathwayEdge> edges = jdbcTemplate.query(
            """
            SELECT id, source_node_id, target_node_id, relationship_id, relationship_type, evidence_references
            FROM research_pathway_edges
            WHERE pathway_id = ?
            """,
            (rs, rowNum) -> new PathwayEdge(
                rs.getObject("id", UUID.class),
                rs.getObject("source_node_id", UUID.class),
                rs.getObject("target_node_id", UUID.class),
                rs.getObject("relationship_id", UUID.class),
                KnowledgeRelationshipType.valueOf(rs.getString("relationship_type")),
                readEvidenceList(rs.getString("evidence_references"))
            ),
            pathwayId
        );
        return Optional.of(new ResearchPathway(
            header.id(), header.ownerUserId(), header.organizationId(), header.title(), header.description(),
            header.rootRecordId(), header.visibility(), header.filters(), nodes, edges,
            header.createdAt(), header.updatedAt()
        ));
    }

    @Override
    public List<ResearchPathwaySummary> findVisibleResearchPathways(UUID userId, boolean platformAdmin, int limit) {
        if (platformAdmin) {
            return jdbcTemplate.query(
                """
                SELECT rp.id, rp.owner_user_id, rp.title, rp.description, rp.root_record_id,
                       rp.visibility, (SELECT COUNT(*) FROM research_pathway_nodes n WHERE n.pathway_id = rp.id) AS node_count,
                       rp.updated_at
                FROM research_pathways rp
                ORDER BY rp.updated_at DESC
                LIMIT ?
                """,
                this::mapPathwaySummary,
                limit
            );
        }
        return jdbcTemplate.query(
            """
            SELECT rp.id, rp.owner_user_id, rp.title, rp.description, rp.root_record_id,
                   rp.visibility, (SELECT COUNT(*) FROM research_pathway_nodes n WHERE n.pathway_id = rp.id) AS node_count,
                   rp.updated_at
            FROM research_pathways rp
            WHERE rp.visibility = 'PUBLIC'
               OR (CAST(? AS UUID) IS NOT NULL AND rp.owner_user_id = CAST(? AS UUID))
               OR (rp.visibility = 'ORGANIZATION' AND CAST(? AS UUID) IS NOT NULL AND EXISTS (
                    SELECT 1 FROM organization_memberships om
                    WHERE om.organization_id = rp.organization_id
                      AND om.user_id = CAST(? AS UUID)
                      AND om.status = 'ACTIVE'
               ))
            ORDER BY rp.updated_at DESC
            LIMIT ?
            """,
            this::mapPathwaySummary,
            userId, userId, userId, userId, limit
        );
    }

    @Override
    public void deleteResearchPathway(UUID pathwayId) {
        jdbcTemplate.update("DELETE FROM research_pathways WHERE id = ?", pathwayId);
    }

    private ArchiveCandidateMetadata mapArchiveCandidate(ResultSet rs, int rowNum) throws SQLException {
        return new ArchiveCandidateMetadata(
            rs.getObject("archive_record_id", UUID.class),
            rs.getObject("collection_id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getObject("category_id", UUID.class),
            rs.getString("category_name"),
            rs.getString("title"),
            rs.getString("description"),
            rs.getString("original_language"),
            rs.getString("original_script"),
            rs.getString("dialect"),
            List.of(),
            "SOURCE_AVAILABLE",
            rs.getString("region"),
            rs.getObject("historical_period_id", UUID.class),
            rs.getString("historical_period_name"),
            rs.getString("visibility"),
            rs.getString("status"),
            rs.getBoolean("ai_indexing_allowed"),
            toInstant(rs.getTimestamp("updated_at"))
        );
    }

    private KnowledgeRelationship mapRelationshipRow(ResultSet rs, int rowNum) throws SQLException {
        String relTypeRaw = rs.getString("relationship_type");
        KnowledgeRelationshipType relType;
        try {
            relType = KnowledgeRelationshipType.valueOf(relTypeRaw);
        } catch (IllegalArgumentException ex) {
            relType = KnowledgeRelationshipType.RELATED_TO;
        }
        String statusRaw = rs.getString("status");
        RelationshipStatus status;
        try {
            status = RelationshipStatus.valueOf(statusRaw);
        } catch (IllegalArgumentException ex) {
            status = RelationshipStatus.UNDER_REVIEW;
        }
        Double conf = rs.getObject("confidence") != null ? rs.getDouble("confidence") : null;
        return new KnowledgeRelationship(
            rs.getObject("id", UUID.class),
            rs.getObject("source_record_id", UUID.class),
            rs.getObject("target_record_id", UUID.class),
            rs.getObject("source_entity_id", UUID.class),
            rs.getObject("target_entity_id", UUID.class),
            parseEntityType(rs.getString("source_entity_type")),
            parseEntityType(rs.getString("target_entity_type")),
            relType,
            rs.getString("description"),
            status,
            parseOrigin(rs.getString("proposal_origin")),
            conf,
            rs.getString("evidence_assessment"),
            rs.getObject("organization_id", UUID.class),
            rs.getObject("created_by", UUID.class),
            rs.getObject("reviewed_by", UUID.class),
            toInstant(rs.getTimestamp("reviewed_at")),
            rs.getString("review_notes"),
            List.of(),
            toInstant(rs.getTimestamp("created_at")),
            toInstant(rs.getTimestamp("updated_at"))
        );
    }

    private List<KnowledgeRelationship> attachEvidence(List<KnowledgeRelationship> rels) {
        if (rels.isEmpty()) {
            return rels;
        }
        List<UUID> ids = rels.stream().map(KnowledgeRelationship::id).toList();
        List<RelationshipEvidence> allEvidence = namedJdbc.query(
            """
            SELECT id, relationship_id, source_record_id, knowledge_document_id, knowledge_chunk_id,
                   source_reference, excerpt, added_by, created_at
            FROM cultural_relationship_evidence
            WHERE relationship_id IN (:ids)
            ORDER BY created_at ASC
            """,
            new MapSqlParameterSource("ids", ids),
            (rs, rowNum) -> new RelationshipEvidence(
                rs.getObject("id", UUID.class),
                rs.getObject("relationship_id", UUID.class),
                rs.getObject("source_record_id", UUID.class),
                rs.getObject("knowledge_document_id", UUID.class),
                rs.getObject("knowledge_chunk_id", UUID.class),
                readMap(rs.getString("source_reference")),
                rs.getString("excerpt"),
                rs.getObject("added_by", UUID.class),
                toInstant(rs.getTimestamp("created_at"))
            )
        );
        Map<UUID, List<RelationshipEvidence>> byRel = new HashMap<>();
        for (RelationshipEvidence ev : allEvidence) {
            byRel.computeIfAbsent(ev.relationshipId(), k -> new ArrayList<>()).add(ev);
        }
        return rels.stream()
            .map(r -> new KnowledgeRelationship(
                r.id(), r.sourceRecordId(), r.targetRecordId(), r.sourceEntityId(), r.targetEntityId(),
                r.sourceEntityType(), r.targetEntityType(), r.relationshipType(), r.description(),
                r.status(), r.proposalOrigin(), r.confidence(), r.evidenceAssessment(),
                r.organizationId(), r.createdBy(), r.reviewedBy(), r.reviewedAt(), r.reviewNotes(),
                byRel.getOrDefault(r.id(), List.of()), r.createdAt(), r.updatedAt()
            ))
            .toList();
    }

    private ResearchPathwaySummary mapPathwaySummary(ResultSet rs, int rowNum) throws SQLException {
        return new ResearchPathwaySummary(
            rs.getObject("id", UUID.class),
            rs.getObject("owner_user_id", UUID.class),
            rs.getString("title"),
            rs.getString("description"),
            rs.getObject("root_record_id", UUID.class),
            PathwayVisibility.valueOf(rs.getString("visibility")),
            rs.getInt("node_count"),
            toInstant(rs.getTimestamp("updated_at"))
        );
    }

    private EntityType parseEntityType(String raw) {
        if (raw == null || raw.isBlank()) return EntityType.ARCHIVE_RECORD;
        try { return EntityType.valueOf(raw); } catch (IllegalArgumentException ex) { return EntityType.ARCHIVE_RECORD; }
    }

    private ProposalOrigin parseOrigin(String raw) {
        if (raw == null || raw.isBlank()) return ProposalOrigin.HUMAN;
        try { return ProposalOrigin.valueOf(raw); } catch (IllegalArgumentException ex) { return ProposalOrigin.HUMAN; }
    }

    private Instant toInstant(Timestamp ts) {
        return ts != null ? ts.toInstant() : null;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }

    private List<String> readStringList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return List.of(); }
    }

    private List<UUID> readUuidList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return List.of(); }
    }

    private List<EvidenceRef> readEvidenceList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return List.of(); }
    }

    private Map<String, Object> readMap(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return Map.of(); }
    }
}
