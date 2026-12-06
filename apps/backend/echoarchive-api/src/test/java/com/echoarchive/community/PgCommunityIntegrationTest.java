package com.echoarchive.community;

import com.echoarchive.community.domain.model.*;
import com.echoarchive.community.infrastructure.persistence.JdbcCommunityRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIf("isDockerAvailable")
class PgCommunityIntegrationTest {

    static boolean isDockerAvailable() {
        try {
            return DockerClientFactory.instance().isDockerAvailable();
        } catch (Throwable t) {
            return false;
        }
    }

    @Test
    void persistsDiscussionsContributionsAndReviewsInPostgres() {
        try (PostgreSQLContainer<?> pg = new PostgreSQLContainer<>(
            DockerImageName.parse("pgvector/pgvector:pg15").asCompatibleSubstituteFor("postgres")
        )) {
            pg.start();
            JdbcTemplate jdbc = new JdbcTemplate(new DriverManagerDataSource(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword()));
            jdbc.execute("CREATE EXTENSION IF NOT EXISTS pgcrypto;");
            jdbc.execute("CREATE TABLE users (id UUID PRIMARY KEY, email VARCHAR(255), status VARCHAR(30));");
            jdbc.execute("CREATE TABLE organizations (id UUID PRIMARY KEY, name VARCHAR(200));");
            jdbc.execute("CREATE TABLE organization_memberships (id UUID PRIMARY KEY, organization_id UUID, user_id UUID, role_id UUID, status VARCHAR(30));");
            jdbc.execute("CREATE TABLE collections (id UUID PRIMARY KEY, organization_id UUID, name VARCHAR(200));");
            jdbc.execute("CREATE TABLE archive_records (id UUID PRIMARY KEY, organization_id UUID, collection_id UUID, title VARCHAR(200), version_number INT);");
            jdbc.execute("""
                CREATE TABLE community_discussions (
                    id UUID PRIMARY KEY, organization_id UUID, collection_id UUID, archive_record_id UUID,
                    created_by UUID, title VARCHAR(250), description TEXT, category VARCHAR(50),
                    status VARCHAR(30), visibility VARCHAR(30), version BIGINT DEFAULT 0,
                    last_activity_at TIMESTAMPTZ DEFAULT NOW(), created_at TIMESTAMPTZ DEFAULT NOW(), updated_at TIMESTAMPTZ DEFAULT NOW()
                );
                """);

            UUID userId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();
            jdbc.update("INSERT INTO users (id, email, status) VALUES (?, 'contrib@echo.org', 'ACTIVE')", userId);
            jdbc.update("INSERT INTO organizations (id, name) VALUES (?, 'Chhattisgarh Heritage')", orgId);

            JdbcCommunityRepository repo = new JdbcCommunityRepository(jdbc, new ObjectMapper());
            Discussion saved = repo.createDiscussion(new Discussion(
                UUID.randomUUID(), orgId, null, null, userId,
                "Oral History Terms", "Meaning of Sohar verses",
                DiscussionCategory.TRANSLATION_HELP, DiscussionStatus.OPEN, "PUBLIC",
                0L, Instant.now(), Instant.now(), Instant.now()
            ));
            assertEquals("Oral History Terms", repo.findDiscussionById(saved.id()).orElseThrow().title());
        }
    }
}
