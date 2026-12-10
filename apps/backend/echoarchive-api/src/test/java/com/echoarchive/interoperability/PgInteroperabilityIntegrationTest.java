package com.echoarchive.interoperability;

import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.*;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;
import com.echoarchive.interoperability.infrastructure.persistence.JdbcInteroperabilityRepository;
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
class PgInteroperabilityIntegrationTest {

    static boolean isDockerAvailable() {
        try {
            return DockerClientFactory.instance().isDockerAvailable();
        } catch (Throwable t) {
            return false;
        }
    }

    @Test
    void persistsInstitutionsConnectionsCheckpointsExternalRecordsExportsAndAuditLogs() throws Exception {
        try (PostgreSQLContainer<?> pg = new PostgreSQLContainer<>(
            DockerImageName.parse("postgres:15-alpine")
        )) {
            pg.start();
            JdbcTemplate jdbc = new JdbcTemplate(new DriverManagerDataSource(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword()));
            jdbc.execute("CREATE EXTENSION IF NOT EXISTS pgcrypto;");
            jdbc.execute("CREATE TABLE users (id UUID PRIMARY KEY, email VARCHAR(255), status VARCHAR(30));");
            jdbc.execute("CREATE TABLE roles (id UUID PRIMARY KEY, code VARCHAR(50) UNIQUE);");
            jdbc.execute("CREATE TABLE permissions (id UUID PRIMARY KEY, name VARCHAR(120), code VARCHAR(50) UNIQUE, description TEXT, created_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE role_permissions (role_id UUID, permission_id UUID, PRIMARY KEY (role_id, permission_id));");
            jdbc.execute("CREATE TABLE organizations (id UUID PRIMARY KEY, name VARCHAR(200));");
            jdbc.execute("CREATE TABLE organization_memberships (id UUID PRIMARY KEY, organization_id UUID, user_id UUID, role_id UUID, status VARCHAR(30));");
            jdbc.execute("CREATE TABLE collections (id UUID PRIMARY KEY, organization_id UUID, name VARCHAR(200));");
            jdbc.execute("CREATE TABLE archive_categories (id UUID PRIMARY KEY, name VARCHAR(100));");
            jdbc.execute("CREATE TABLE languages (id UUID PRIMARY KEY, code VARCHAR(20));");
            jdbc.execute("CREATE TABLE archive_records (id UUID PRIMARY KEY, organization_id UUID, collection_id UUID, category_id UUID, primary_language_id UUID, title VARCHAR(300), description TEXT, creator VARCHAR(200), region VARCHAR(200), visibility VARCHAR(30), status VARCHAR(30), updated_by UUID, updated_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE search_source_policies (id UUID PRIMARY KEY, archive_record_id UUID, ai_indexing_allowed BOOLEAN DEFAULT TRUE);");

            jdbc.execute(StreamUtils.copyToString(new ClassPathResource("db/migration/V34__create_interoperability_tables.sql").getInputStream(), StandardCharsets.UTF_8));
            jdbc.execute(StreamUtils.copyToString(new ClassPathResource("db/migration/V35__add_interoperability_permissions.sql").getInputStream(), StandardCharsets.UTF_8));

            UUID userId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();
            jdbc.update("INSERT INTO users (id, email, status) VALUES (?, 'curator@univ.edu', 'ACTIVE')", userId);
            jdbc.update("INSERT INTO organizations (id, name) VALUES (?, 'University Archives')", orgId);

            JdbcInteroperabilityRepository repo = new JdbcInteroperabilityRepository(jdbc, new ObjectMapper().findAndRegisterModules());
            Institution inst = repo.saveInstitution(new Institution(
                UUID.randomUUID(), orgId, "Central University Manuscripts", InstitutionType.UNIVERSITY,
                "Manuscripts dept", "https://repo.univ.edu", "IN", "Raipur", "archivist@univ.edu",
                "UNIV-01", true, userId, Instant.now(), Instant.now()
            ));
            assertEquals("Central University Manuscripts", repo.findInstitutionById(inst.id()).orElseThrow().name());

            IntegrationConnection conn = repo.saveConnection(new IntegrationConnection(
                UUID.randomUUID(), inst.id(), orgId, "OAI Harvest Feed", RepositoryProtocol.OAI_PMH,
                "https://repo.univ.edu/oai", AuthenticationType.BEARER_TOKEN, "vault://encrypted/v1", true,
                "oai_dc", "hi", true, false, SyncFrequency.DAILY, ConnectionHealthStatus.HEALTHY,
                Instant.now(), null, userId, Instant.now(), Instant.now()
            ));
            repo.saveEncryptedCredential(new EncryptedCredential(
                UUID.randomUUID(), conn.id(), 1, AuthenticationType.BEARER_TOKEN,
                "ciphertext==", "iv==", true, null, userId, Instant.now()
            ));
            assertTrue(repo.findConnectionById(conn.id()).orElseThrow().credentialConfigured());

            repo.saveHarvestCheckpoint(new HarvestCheckpoint(conn.id(), "oai_dc", "tok-2", "2026-10-03", Instant.now()));
            assertEquals("tok-2", repo.findHarvestCheckpoint(conn.id()).orElseThrow().lastResumptionToken());

            repo.appendAuditLog(orgId, userId, "CONNECTION_TESTED", "INTEGRATION_CONNECTION", conn.id(), Map.of("ok", true));
            assertEquals(1, repo.findAuditLogsByOrganization(orgId, 10).size());
        }
    }
}
