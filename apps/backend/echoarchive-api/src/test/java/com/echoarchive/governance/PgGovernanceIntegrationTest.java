package com.echoarchive.governance;

import com.echoarchive.governance.domain.model.GovernanceModels.*;
import com.echoarchive.governance.infrastructure.persistence.JdbcGovernanceRepository;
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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIf("isDockerAvailable")
class PgGovernanceIntegrationTest {

    static boolean isDockerAvailable() {
        try {
            return DockerClientFactory.instance().isDockerAvailable();
        } catch (Throwable t) {
            return false;
        }
    }

    @Test
    void executesGovernanceMigrationsAndPersistsRightsConsentsDeletionsAndReliabilityState() throws Exception {
        try (PostgreSQLContainer<?> pg = new PostgreSQLContainer<>(
            DockerImageName.parse("postgres:15-alpine")
        )) {
            pg.start();
            JdbcTemplate jdbc = new JdbcTemplate(new DriverManagerDataSource(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword()));
            jdbc.execute("CREATE EXTENSION IF NOT EXISTS pgcrypto;");
            jdbc.execute("CREATE TABLE users (id UUID PRIMARY KEY, email VARCHAR(255), display_name VARCHAR(200), status VARCHAR(30), created_at TIMESTAMPTZ DEFAULT NOW(), updated_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE roles (id UUID PRIMARY KEY, code VARCHAR(50) UNIQUE);");
            jdbc.execute("CREATE TABLE permissions (id UUID PRIMARY KEY, name VARCHAR(120), code VARCHAR(100) UNIQUE, description TEXT, created_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE role_permissions (role_id UUID, permission_id UUID, PRIMARY KEY (role_id, permission_id));");
            jdbc.execute("CREATE TABLE organizations (id UUID PRIMARY KEY, name VARCHAR(200));");
            jdbc.execute("CREATE TABLE collections (id UUID PRIMARY KEY, organization_id UUID, name VARCHAR(200));");
            jdbc.execute("CREATE TABLE archive_records (id UUID PRIMARY KEY, organization_id UUID, collection_id UUID, contributor_id UUID, created_by UUID, historical_period_id UUID, title VARCHAR(300), visibility VARCHAR(30), status VARCHAR(30), created_at TIMESTAMPTZ DEFAULT NOW(), updated_by UUID, updated_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE media_assets (id UUID PRIMARY KEY, organization_id UUID, archive_record_id UUID, status VARCHAR(50));");
            jdbc.execute("CREATE TABLE processing_jobs (id UUID PRIMARY KEY, status VARCHAR(30), next_retry_at TIMESTAMPTZ);");
            jdbc.execute("CREATE TABLE outbox_events (id UUID PRIMARY KEY, published BOOLEAN DEFAULT FALSE, created_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE discovery_profiles (user_id UUID PRIMARY KEY);");
            jdbc.execute("CREATE TABLE search_source_policies (id UUID PRIMARY KEY, source_type VARCHAR(50), source_id UUID, organization_id UUID, archive_record_id UUID, ai_indexing_allowed BOOLEAN, public_search_allowed BOOLEAN, cultural_sensitivity VARCHAR(40), updated_by UUID, created_at TIMESTAMPTZ, updated_at TIMESTAMPTZ, UNIQUE (source_type, source_id));");

            jdbc.execute(StreamUtils.copyToString(new ClassPathResource("db/migration/V36__create_governance_security_and_lifecycle_tables.sql").getInputStream(), StandardCharsets.UTF_8));
            jdbc.execute(StreamUtils.copyToString(new ClassPathResource("db/migration/V37__add_performance_indexes.sql").getInputStream(), StandardCharsets.UTF_8));
            jdbc.execute(StreamUtils.copyToString(new ClassPathResource("db/migration/V38__add_governance_permissions.sql").getInputStream(), StandardCharsets.UTF_8));

            UUID userId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();
            UUID colId = UUID.randomUUID();
            UUID recId = UUID.randomUUID();
            jdbc.update("INSERT INTO users (id, email, display_name, status) VALUES (?, 'contributor@echo.test', 'Contributor', 'ACTIVE')", userId);
            jdbc.update("INSERT INTO organizations (id, name) VALUES (?, 'Folk Archive')", orgId);
            jdbc.update("INSERT INTO collections (id, organization_id, name) VALUES (?, ?, 'Oral Histories')", colId, orgId);
            jdbc.update("INSERT INTO archive_records (id, organization_id, collection_id, contributor_id, created_by, title, visibility, status) VALUES (?, ?, ?, ?, ?, 'Village Wedding Song', 'PUBLIC', 'PUBLISHED')", recId, orgId, colId, userId, userId);

            JdbcGovernanceRepository repo = new JdbcGovernanceRepository(jdbc, new ObjectMapper().findAndRegisterModules());
            assertFalse(repo.findAllDataClassifications().isEmpty());

            repo.saveCulturalRightsPolicy(new CulturalRightsPolicy(
                recId, orgId, "PUBLIC", true, false, false, false, false, false, false, false, false,
                1, userId, Instant.now()
            ));
            assertFalse(repo.findCulturalRightsPolicy(recId).orElseThrow().aiIndexAllowed());

            ConsentRecord consent = repo.saveConsentRecord(new ConsentRecord(
                UUID.randomUUID(), orgId, recId, null, "Elder Speaker", null, "Preservation", "Audio only",
                List.of("ARCHIVE"), "FORM-01", Instant.now(), null, null, null, ConsentStatus.ACTIVE, userId, Instant.now()
            ));
            assertEquals(ConsentStatus.REVOKED, repo.revokeConsent(consent.id(), "Community request").status());

            // Preservation-safe anonymization preserves published record count
            var counts = repo.executePreservationSafeUserAnonymization(userId, orgId);
            assertEquals(1, counts.preservedArchiveCount());
        }
    }
}
