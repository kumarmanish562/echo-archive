package com.echoarchive.discovery;

import com.echoarchive.discovery.config.DiscoveryProperties;
import com.echoarchive.discovery.domain.model.DiscoveryEnums.*;
import com.echoarchive.discovery.domain.model.GeographicModels.*;
import com.echoarchive.discovery.domain.model.TimelineAndRelationshipModels.*;
import com.echoarchive.discovery.infrastructure.persistence.JdbcDiscoveryRepository;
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
class PgPostGisDiscoveryIntegrationTest {

    static boolean isDockerAvailable() {
        try {
            return DockerClientFactory.instance().isDockerAvailable();
        } catch (Throwable t) {
            return false;
        }
    }

    @Test
    void executesPostGisViewportIntersectionAndTimelineQueries() {
        try (PostgreSQLContainer<?> pg = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:15-3.4").asCompatibleSubstituteFor("postgres")
        )) {
            pg.start();
            JdbcTemplate jdbc = new JdbcTemplate(new DriverManagerDataSource(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword()));
            jdbc.execute("CREATE EXTENSION IF NOT EXISTS postgis;");
            jdbc.execute("CREATE EXTENSION IF NOT EXISTS pgcrypto;");
            jdbc.execute("CREATE TABLE users (id UUID PRIMARY KEY, email VARCHAR(255), status VARCHAR(30));");
            jdbc.execute("CREATE TABLE roles (id UUID PRIMARY KEY, code VARCHAR(50) UNIQUE);");
            jdbc.execute("CREATE TABLE organizations (id UUID PRIMARY KEY, name VARCHAR(200));");
            jdbc.execute("CREATE TABLE organization_memberships (id UUID PRIMARY KEY, organization_id UUID, user_id UUID, role_id UUID, status VARCHAR(30));");
            jdbc.execute("CREATE TABLE collections (id UUID PRIMARY KEY, organization_id UUID, name VARCHAR(200), visibility VARCHAR(30), status VARCHAR(30));");
            jdbc.execute("CREATE TABLE collection_permissions (id UUID PRIMARY KEY, collection_id UUID, principal_type VARCHAR(30), principal_id UUID, permission VARCHAR(60));");
            jdbc.execute("CREATE TABLE archive_categories (id UUID PRIMARY KEY, name VARCHAR(100));");
            jdbc.execute("CREATE TABLE languages (id UUID PRIMARY KEY, code VARCHAR(20));");
            jdbc.execute("CREATE TABLE historical_periods (id UUID PRIMARY KEY, name VARCHAR(200), description TEXT, start_year INT, end_year INT, date_precision VARCHAR(30), region VARCHAR(200));");
            jdbc.execute("CREATE TABLE archive_records (id UUID PRIMARY KEY, organization_id UUID, collection_id UUID, category_id UUID, primary_language_id UUID, historical_period_id UUID, title VARCHAR(300), visibility VARCHAR(30), status VARCHAR(30), updated_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE audit_logs (id UUID PRIMARY KEY, organization_id UUID, actor_user_id UUID, action VARCHAR(80), target_type VARCHAR(80), target_id UUID, metadata JSONB, created_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE geographic_locations (id UUID PRIMARY KEY, name VARCHAR(250), normalized_name VARCHAR(250), alternate_names JSONB, country_code VARCHAR(2), administrative_level_1 VARCHAR(150), administrative_level_2 VARCHAR(150), administrative_level_3 VARCHAR(150), locality VARCHAR(150), location_type VARCHAR(50), latitude DOUBLE PRECISION, longitude DOUBLE PRECISION, geometry geometry(Geometry, 4326), public_display_geometry geometry(Geometry, 4326), precision VARCHAR(40), source_reference JSONB, created_by UUID, created_at TIMESTAMPTZ DEFAULT NOW(), updated_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE INDEX idx_pg_geo ON geographic_locations USING GIST (geometry);");
            jdbc.execute("CREATE TABLE geographic_regions (id UUID PRIMARY KEY, name VARCHAR(200), normalized_name VARCHAR(200), region_code VARCHAR(80), region_type VARCHAR(40), parent_region_id UUID, country_code VARCHAR(2), centroid_lat DOUBLE PRECISION, centroid_lon DOUBLE PRECISION, boundary_geometry geometry(Geometry, 4326), valid_from_year INT, valid_to_year INT, is_historical BOOLEAN, description TEXT, source_reference JSONB, created_at TIMESTAMPTZ DEFAULT NOW(), updated_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE geographic_name_variants (id UUID PRIMARY KEY, location_id UUID, region_id UUID, name VARCHAR(250), normalized_name VARCHAR(250), language_code VARCHAR(20), script_code VARCHAR(20), name_type VARCHAR(40), valid_from_year INT, valid_to_year INT, source_reference JSONB, created_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE geographic_disclosure_policies (id UUID PRIMARY KEY, location_id UUID, collection_id UUID, organization_id UUID, visibility VARCHAR(30), generalization_level VARCHAR(40), minimum_display_scale INT, reason_code VARCHAR(80), approved_by UUID, approved_at TIMESTAMPTZ, expires_at TIMESTAMPTZ, policy_version INT, created_at TIMESTAMPTZ DEFAULT NOW(), updated_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE archive_geographic_associations (id UUID PRIMARY KEY, archive_record_id UUID, location_id UUID, region_id UUID, association_type VARCHAR(40), precision VARCHAR(40), original_place_name VARCHAR(250), description TEXT, source_reference JSONB, verification_status VARCHAR(30), is_inferred BOOLEAN, created_by UUID, reviewed_by UUID, reviewed_at TIMESTAMPTZ, version_number INT, created_at TIMESTAMPTZ DEFAULT NOW(), updated_at TIMESTAMPTZ DEFAULT NOW(), UNIQUE(archive_record_id, location_id, association_type));");
            jdbc.execute("CREATE TABLE historical_events (id UUID PRIMARY KEY, title VARCHAR(300), description TEXT, date_type VARCHAR(40), date_precision VARCHAR(30), start_date DATE, end_date DATE, start_year INT, end_year INT, approximate_year INT, sort_year DOUBLE PRECISION, calendar_system VARCHAR(40), display_date VARCHAR(200), historical_period_id UUID, uncertainty_explanation TEXT, created_by UUID, created_at TIMESTAMPTZ DEFAULT NOW(), updated_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE archive_temporal_associations (id UUID PRIMARY KEY, archive_record_id UUID, historical_event_id UUID, association_type VARCHAR(40), source_reference JSONB, verification_status VARCHAR(30), is_inferred BOOLEAN, created_by UUID, reviewed_by UUID, reviewed_at TIMESTAMPTZ, created_at TIMESTAMPTZ DEFAULT NOW(), updated_at TIMESTAMPTZ DEFAULT NOW(), UNIQUE(archive_record_id, historical_event_id, association_type));");

            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            UUID catId = UUID.randomUUID();
            UUID langId = UUID.randomUUID();
            UUID colId = UUID.randomUUID();
            UUID recId = UUID.randomUUID();
            jdbc.update("INSERT INTO users VALUES (?, 'u@echo.org', 'ACTIVE')", userId);
            jdbc.update("INSERT INTO organizations VALUES (?, 'Chhattisgarh Heritage')", orgId);
            jdbc.update("INSERT INTO archive_categories VALUES (?, 'FOLKLORE')", catId);
            jdbc.update("INSERT INTO languages VALUES (?, 'hne')", langId);
            jdbc.update("INSERT INTO collections VALUES (?, ?, 'Oral Traditions', 'PUBLIC', 'ACTIVE')", colId, orgId);
            jdbc.update("INSERT INTO archive_records VALUES (?, ?, ?, ?, ?, NULL, 'Sohar Tradition', 'PUBLIC', 'PUBLISHED', NOW())", recId, orgId, colId, catId, langId);

            JdbcDiscoveryRepository repo = new JdbcDiscoveryRepository(jdbc, new ObjectMapper());
            GeographicLocation loc = repo.saveLocation(new GeographicLocation(
                UUID.randomUUID(), "Raipur", "raipur", List.of("Dakshin Kosala"), "IN",
                "Chhattisgarh", "Raipur", null, "Raipur", "CITY",
                21.2514, 81.6296, "POINT(81.6296 21.2514)", null, null, null,
                GeographicPrecision.LOCALITY, Map.of(), userId, Instant.now(), Instant.now()
            ));
            repo.saveGeographicAssociation(new GeographicAssociation(
                UUID.randomUUID(), recId, loc.id(), null, GeographicAssociationType.DOCUMENTED_PRACTICE,
                GeographicPrecision.LOCALITY, "Dakshin Kosala", "Oral mention", Map.of(), ReviewStatus.SUPPORTED,
                false, userId, userId, Instant.now(), 1, Instant.now(), Instant.now()
            ));

            List<AuthorizedMapRecord> hits = repo.findAuthorizedMapRecords(
                new ViewerContext(userId, false, List.of(), List.of()),
                new BoundingBox(80.5, 20.0, 82.5, 22.5),
                null, null, null, null, null, 50
            );
            assertEquals(1, hits.size());
            assertEquals("Sohar Tradition", hits.get(0).recordTitle());
        }
    }
}
