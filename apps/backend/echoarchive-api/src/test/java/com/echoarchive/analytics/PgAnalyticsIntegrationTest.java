package com.echoarchive.analytics;

import com.echoarchive.analytics.config.AnalyticsProperties;
import com.echoarchive.analytics.domain.model.AnalyticsEnums.*;
import com.echoarchive.analytics.domain.model.AnalyticsModels.*;
import com.echoarchive.analytics.domain.service.AnalyticsEventService;
import com.echoarchive.analytics.domain.service.MetricCalculationService;
import com.echoarchive.analytics.infrastructure.persistence.JdbcAnalyticsRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIf("isDockerAvailable")
class PgAnalyticsIntegrationTest {

    static boolean isDockerAvailable() {
        try {
            return DockerClientFactory.instance().isDockerAvailable();
        } catch (Throwable t) {
            return false;
        }
    }

    @Test
    void executesArchiveMediaLanguageGeographyCommunityQueriesAndSnapshotsInPostgres() {
        try (PostgreSQLContainer<?> pg = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:15-3.4").asCompatibleSubstituteFor("postgres")
        )) {
            pg.start();
            JdbcTemplate jdbc = new JdbcTemplate(new DriverManagerDataSource(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword()));
            jdbc.execute("CREATE EXTENSION IF NOT EXISTS postgis;");
            jdbc.execute("CREATE EXTENSION IF NOT EXISTS pgcrypto;");
            jdbc.execute("CREATE TABLE users (id UUID PRIMARY KEY, email VARCHAR(255), status VARCHAR(30));");
            jdbc.execute("CREATE TABLE organizations (id UUID PRIMARY KEY, name VARCHAR(200), status VARCHAR(30));");
            jdbc.execute("CREATE TABLE archive_categories (id UUID PRIMARY KEY, name VARCHAR(100));");
            jdbc.execute("CREATE TABLE languages (id UUID PRIMARY KEY, code VARCHAR(20), name VARCHAR(100));");
            jdbc.execute("CREATE TABLE dialects (id UUID PRIMARY KEY, language_id UUID, name VARCHAR(150));");
            jdbc.execute("CREATE TABLE historical_periods (id UUID PRIMARY KEY, name VARCHAR(200));");
            jdbc.execute("CREATE TABLE collections (id UUID PRIMARY KEY, organization_id UUID, name VARCHAR(200), visibility VARCHAR(30), status VARCHAR(30));");
            jdbc.execute("CREATE TABLE archive_records (id UUID PRIMARY KEY, organization_id UUID, collection_id UUID, category_id UUID, primary_language_id UUID, historical_period_id UUID, title VARCHAR(300), visibility VARCHAR(30), status VARCHAR(30), created_at TIMESTAMPTZ DEFAULT NOW(), updated_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE media_assets (id UUID PRIMARY KEY, organization_id UUID, archive_record_id UUID, media_type VARCHAR(50), file_size_bytes BIGINT, status VARCHAR(30));");
            jdbc.execute("CREATE TABLE processing_jobs (id UUID PRIMARY KEY, organization_id UUID, media_asset_id UUID, processing_type VARCHAR(50), status VARCHAR(30), attempt_count INT, started_at TIMESTAMPTZ, completed_at TIMESTAMPTZ);");
            jdbc.execute("CREATE TABLE processing_results (id UUID PRIMARY KEY, job_id UUID, status VARCHAR(30));");
            jdbc.execute("CREATE TABLE transcriptions (id UUID PRIMARY KEY, archive_record_id UUID, language_id UUID, dialect_id UUID, status VARCHAR(40), source_type VARCHAR(40));");
            jdbc.execute("CREATE TABLE translations (id UUID PRIMARY KEY, source_transcription_id UUID, target_language_id UUID, status VARCHAR(40));");
            jdbc.execute("CREATE TABLE geographic_locations (id UUID PRIMARY KEY, country_code VARCHAR(2), administrative_level_1 VARCHAR(150));");
            jdbc.execute("CREATE TABLE geographic_disclosure_policies (id UUID PRIMARY KEY, location_id UUID, visibility VARCHAR(30));");
            jdbc.execute("CREATE TABLE archive_geographic_associations (id UUID PRIMARY KEY, archive_record_id UUID, location_id UUID, region_id UUID, precision VARCHAR(40));");
            jdbc.execute("CREATE TABLE historical_events (id UUID PRIMARY KEY, date_precision VARCHAR(30));");
            jdbc.execute("CREATE TABLE archive_temporal_associations (id UUID PRIMARY KEY, archive_record_id UUID, historical_event_id UUID, verification_status VARCHAR(30));");
            jdbc.execute("CREATE TABLE knowledge_contributions (id UUID PRIMARY KEY, organization_id UUID, contributor_id UUID, status VARCHAR(40), submitted_at TIMESTAMPTZ, created_at TIMESTAMPTZ DEFAULT NOW(), updated_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE community_discussions (id UUID PRIMARY KEY, organization_id UUID, created_by UUID);");
            jdbc.execute("CREATE TABLE community_annotations (id UUID PRIMARY KEY, organization_id UUID, created_by UUID, status VARCHAR(30));");
            jdbc.execute("CREATE TABLE community_reports (id UUID PRIMARY KEY, organization_id UUID, status VARCHAR(30));");
            jdbc.execute("CREATE TABLE search_query_audit_logs (id UUID PRIMARY KEY, organization_id UUID, search_mode VARCHAR(20), result_count INT, latency_ms BIGINT);");
            jdbc.execute("CREATE TABLE search_quality_evaluations (id UUID PRIMARY KEY, precision_at_k DOUBLE PRECISION, recall_at_k DOUBLE PRECISION, mrr DOUBLE PRECISION, created_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE ai_generation_events (id UUID PRIMARY KEY, organization_id UUID, status VARCHAR(30), retrieval_duration_ms BIGINT, generation_duration_ms BIGINT);");
            jdbc.execute("CREATE TABLE ai_conversations (id UUID PRIMARY KEY, organization_id UUID);");
            jdbc.execute("CREATE TABLE ai_messages (id UUID PRIMARY KEY, conversation_id UUID, role VARCHAR(20), answer_status VARCHAR(40));");
            jdbc.execute("CREATE TABLE ai_citations (id UUID PRIMARY KEY, message_id UUID);");
            jdbc.execute("CREATE TABLE ai_feedback (id UUID PRIMARY KEY, message_id UUID, rating VARCHAR(30));");
            jdbc.execute("CREATE TABLE analytics_events (id UUID PRIMARY KEY, event_id VARCHAR(180) UNIQUE, event_type VARCHAR(60), organization_id UUID, archive_record_id UUID, actor_id UUID, session_id VARCHAR(120), source VARCHAR(30), schema_version INT, occurred_at TIMESTAMPTZ, metadata JSONB, retention_until TIMESTAMPTZ);");
            jdbc.execute("CREATE TABLE analytics_snapshots (id UUID PRIMARY KEY, organization_id UUID, scope_type VARCHAR(30), metric_key VARCHAR(120), period_type VARCHAR(20), period_start DATE, period_end DATE, dimension_type VARCHAR(60), dimension_value VARCHAR(180), metric_value NUMERIC(18,4), sample_count BIGINT, calculated_at TIMESTAMPTZ, calculation_version INT);");
            jdbc.execute("CREATE UNIQUE INDEX uq_an_snap ON analytics_snapshots (COALESCE(organization_id, '00000000-0000-0000-0000-000000000000'::uuid), scope_type, metric_key, period_type, period_start, dimension_type, dimension_value);");

            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            UUID catId = UUID.randomUUID();
            UUID langId = UUID.randomUUID();
            UUID colId = UUID.randomUUID();
            UUID recId = UUID.randomUUID();

            jdbc.update("INSERT INTO users VALUES (?, 'mgr@echo.org', 'ACTIVE')", userId);
            jdbc.update("INSERT INTO organizations VALUES (?, 'Chhattisgarh Archive', 'ACTIVE')", orgId);
            jdbc.update("INSERT INTO archive_categories VALUES (?, 'FOLKLORE')", catId);
            jdbc.update("INSERT INTO languages VALUES (?, 'hne', 'Chhattisgarhi')", langId);
            jdbc.update("INSERT INTO collections VALUES (?, ?, 'Oral Songs', 'PUBLIC', 'ACTIVE')", colId, orgId);
            jdbc.update("INSERT INTO archive_records VALUES (?, ?, ?, ?, ?, NULL, 'Sohar Song', 'PUBLIC', 'PUBLISHED', NOW(), NOW())", recId, orgId, colId, catId, langId);

            JdbcAnalyticsRepository repo = new JdbcAnalyticsRepository(jdbc, new ObjectMapper(), new MetricCalculationService());
            AnalyticsFilter filter = new AnalyticsFilter(orgId, LocalDate.now().minusDays(30), LocalDate.now(), null, null, null, null, null, null, "UTC");
            ArchiveAnalyticsMetrics archive = repo.queryArchiveAnalytics(filter, true);
            assertEquals(1, archive.totalRecords());
            assertEquals(100.0, archive.publicationRate());

            AnalyticsEventService eventService = new AnalyticsEventService(repo, new AnalyticsProperties(), null);
            assertTrue(eventService.ingestEvent("pg-evt-1", AnalyticsEventType.ARCHIVE_RECORD_VIEWED, orgId, recId, userId, "s-1", "WEB", Instant.now(), Map.of("category", "FOLKLORE")));
            assertFalse(eventService.ingestEvent("pg-evt-1", AnalyticsEventType.ARCHIVE_RECORD_VIEWED, orgId, recId, userId, "s-1", "WEB", Instant.now(), Map.of("category", "FOLKLORE")));

            repo.upsertSnapshot(new AnalyticsSnapshot(UUID.randomUUID(), orgId, AnalyticsScope.ORGANIZATION, "archive.total_records", PeriodType.DAILY, LocalDate.now(), LocalDate.now(), "ALL", "ALL", BigDecimal.ONE, 1, Instant.now(), 1));
        }
    }
}
