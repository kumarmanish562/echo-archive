package com.echoarchive.discoveryintelligence;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.*;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import com.echoarchive.discoveryintelligence.infrastructure.persistence.JdbcDiscoveryIntelligenceRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.util.StreamUtils;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIf("isDockerAvailable")
class PgDiscoveryIntelligenceIntegrationTest {

    static boolean isDockerAvailable() {
        try {
            return DockerClientFactory.instance().isDockerAvailable();
        } catch (Throwable t) {
            return false;
        }
    }

    @Test
    void persistsAndQueriesRelationshipsProfilesPathwaysAndFeedbackInPostgres() throws Exception {
        try (PostgreSQLContainer<?> pg = new PostgreSQLContainer<>(
            DockerImageName.parse("postgres:15-alpine")
        )) {
            pg.start();
            JdbcTemplate jdbc = new JdbcTemplate(new DriverManagerDataSource(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword()));
            jdbc.execute("CREATE EXTENSION IF NOT EXISTS pgcrypto;");
            jdbc.execute("CREATE TABLE users (id UUID PRIMARY KEY, email VARCHAR(255), status VARCHAR(30));");
            jdbc.execute("CREATE TABLE roles (id UUID PRIMARY KEY, code VARCHAR(50) UNIQUE);");
            jdbc.execute("CREATE TABLE permissions (id UUID PRIMARY KEY, name VARCHAR(120), code VARCHAR(120) UNIQUE, description TEXT, created_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE role_permissions (role_id UUID, permission_id UUID, PRIMARY KEY (role_id, permission_id));");
            jdbc.execute("CREATE TABLE organizations (id UUID PRIMARY KEY, name VARCHAR(200));");
            jdbc.execute("CREATE TABLE organization_memberships (id UUID PRIMARY KEY, organization_id UUID, user_id UUID, role_id UUID, status VARCHAR(30));");
            jdbc.execute("CREATE TABLE collections (id UUID PRIMARY KEY, organization_id UUID, name VARCHAR(200), visibility VARCHAR(30), status VARCHAR(30));");
            jdbc.execute("CREATE TABLE archive_categories (id UUID PRIMARY KEY, name VARCHAR(100));");
            jdbc.execute("CREATE TABLE languages (id UUID PRIMARY KEY, code VARCHAR(20), script VARCHAR(50));");
            jdbc.execute("CREATE TABLE historical_periods (id UUID PRIMARY KEY, name VARCHAR(200));");
            jdbc.execute("CREATE TABLE archive_records (id UUID PRIMARY KEY, organization_id UUID, collection_id UUID, category_id UUID, primary_language_id UUID, historical_period_id UUID, title VARCHAR(300), description TEXT, region VARCHAR(200), visibility VARCHAR(30), status VARCHAR(30), updated_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE search_source_policies (id UUID PRIMARY KEY, archive_record_id UUID, ai_indexing_allowed BOOLEAN DEFAULT TRUE, cultural_sensitivity VARCHAR(40) DEFAULT 'STANDARD');");
            jdbc.execute("CREATE TABLE cultural_relationships (id UUID PRIMARY KEY, source_record_id UUID NOT NULL REFERENCES archive_records(id) ON DELETE CASCADE, target_record_id UUID NOT NULL REFERENCES archive_records(id) ON DELETE CASCADE, relationship_type VARCHAR(40) NOT NULL, description TEXT, status VARCHAR(30) NOT NULL DEFAULT 'UNDER_REVIEW', created_by UUID REFERENCES users(id), reviewed_by UUID REFERENCES users(id), reviewed_at TIMESTAMPTZ, review_notes TEXT, created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW());");
            jdbc.execute("CREATE TABLE cultural_relationship_evidence (id UUID PRIMARY KEY, relationship_id UUID NOT NULL REFERENCES cultural_relationships(id) ON DELETE CASCADE, source_record_id UUID REFERENCES archive_records(id) ON DELETE SET NULL, knowledge_document_id UUID, knowledge_chunk_id UUID, source_reference JSONB NOT NULL DEFAULT '{}'::jsonb, created_at TIMESTAMPTZ NOT NULL DEFAULT NOW());");

            String v32 = StreamUtils.copyToString(new ClassPathResource("db/migration/V32__create_discovery_intelligence_tables.sql").getInputStream(), StandardCharsets.UTF_8);
            String v33 = StreamUtils.copyToString(new ClassPathResource("db/migration/V33__add_discovery_intelligence_permissions.sql").getInputStream(), StandardCharsets.UTF_8);
            jdbc.execute(v32);
            jdbc.execute(v33);

            UUID userId = UUID.randomUUID();
            UUID reviewerId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();
            UUID colId = UUID.randomUUID();
            UUID catId = UUID.randomUUID();
            UUID langId = UUID.randomUUID();
            UUID periodId = UUID.randomUUID();
            UUID rec1 = UUID.randomUUID();
            UUID rec2 = UUID.randomUUID();

            jdbc.update("INSERT INTO users (id, email, status) VALUES (?, 'researcher@echo.test', 'ACTIVE')", userId);
            jdbc.update("INSERT INTO users (id, email, status) VALUES (?, 'reviewer@echo.test', 'ACTIVE')", reviewerId);
            jdbc.update("INSERT INTO organizations (id, name) VALUES (?, 'Chhattisgarh Heritage Trust')", orgId);
            jdbc.update("INSERT INTO collections (id, organization_id, name, visibility, status) VALUES (?, ?, 'Harvest Traditions', 'PUBLIC', 'PUBLISHED')", colId, orgId);
            jdbc.update("INSERT INTO archive_categories (id, name) VALUES (?, 'ORAL_HISTORY')", catId);
            jdbc.update("INSERT INTO languages (id, code, script) VALUES (?, 'hne', 'Devanagari')", langId);
            jdbc.update("INSERT INTO historical_periods (id, name) VALUES (?, 'Modern Era')", periodId);
            jdbc.update("INSERT INTO archive_records (id, organization_id, collection_id, category_id, primary_language_id, historical_period_id, title, description, region, visibility, status) VALUES (?, ?, ?, ?, ?, ?, 'Hareli Song', 'Harvest celebration', 'Raipur', 'PUBLIC', 'PUBLISHED')", rec1, orgId, colId, catId, langId, periodId);
            jdbc.update("INSERT INTO archive_records (id, organization_id, collection_id, category_id, primary_language_id, historical_period_id, title, description, region, visibility, status) VALUES (?, ?, ?, ?, ?, ?, 'Mandar Drum', 'Traditional percussion', 'Raipur', 'PUBLIC', 'PUBLISHED')", rec2, orgId, colId, catId, langId, periodId);

            JdbcDiscoveryIntelligenceRepository repo = new JdbcDiscoveryIntelligenceRepository(jdbc, new ObjectMapper().findAndRegisterModules());

            // Profile round-trip
            repo.saveDiscoveryProfile(new DiscoveryProfile(
                userId, List.of("hne", "hi"), List.of("Raipur"), List.of("ORAL_HISTORY"),
                List.of(periodId), List.of("FOLK_MUSIC"), "HYBRID", true, false, Instant.now()
            ));
            assertEquals(List.of("hne", "hi"), repo.findDiscoveryProfile(userId).orElseThrow().preferredLanguages());

            // Relationship proposal -> review -> active graph query
            UUID relId = UUID.randomUUID();
            repo.saveRelationship(new KnowledgeRelationship(
                relId, rec1, rec2, null, null, EntityType.ARCHIVE_RECORD, EntityType.ARCHIVE_RECORD,
                KnowledgeRelationshipType.USES_INSTRUMENT, "Performed with Mandar drum", RelationshipStatus.PROPOSED,
                ProposalOrigin.AI_PROPOSED, 0.88, "Mentioned in transcript", orgId, userId, null, null, null,
                List.of(new RelationshipEvidence(UUID.randomUUID(), relId, rec1, null, null, Map.of("segment", "s1"), "Mandar accompanies Hareli song", userId, Instant.now())),
                Instant.now(), Instant.now()
            ));
            assertTrue(repo.findRelationshipsForRecord(rec1, true).isEmpty());

            repo.updateRelationshipStatus(relId, RelationshipStatus.PROPOSED, RelationshipStatus.APPROVED, reviewerId, "Confirmed by archivist");
            assertEquals(1, repo.findRelationshipsForRecord(rec1, true).size());
            assertEquals(1, repo.findRelationshipReviewHistory(relId).size());

            // Pathway + feedback + metrics
            UUID n1 = UUID.randomUUID();
            UUID n2 = UUID.randomUUID();
            ResearchPathway pathway = repo.saveResearchPathway(new ResearchPathway(
                UUID.randomUUID(), userId, orgId, "Harvest Music Trail", "Explore songs & drums",
                rec1, PathwayVisibility.PUBLIC, Map.of(),
                List.of(
                    new PathwayNode(n1, rec1, null, "Hareli Song", "hne", "Raipur", "Modern Era", 1, "Start"),
                    new PathwayNode(n2, rec2, null, "Mandar Drum", "hne", "Raipur", "Modern Era", 2, "Instrument")
                ),
                List.of(new PathwayEdge(UUID.randomUUID(), n1, n2, relId, KnowledgeRelationshipType.USES_INSTRUMENT, List.of())),
                Instant.now(), Instant.now()
            ));
            assertEquals(2, repo.findResearchPathwayById(pathway.id()).orElseThrow().nodes().size());

            repo.saveFeedback(new RecommendationFeedback(
                UUID.randomUUID(), null, userId, rec2, RecommendationCategory.RELATED_RECORDS,
                FeedbackType.RELEVANT, "Accurate instrument connection", Instant.now()
            ));
            var metrics = repo.getMetrics();
            assertEquals(1L, metrics.activeRelationshipsCount());
            assertEquals(1L, metrics.totalFeedbackCount());
            assertEquals(1.0, metrics.relevantFeedbackRatio(), 0.001);
        }
    }
}
