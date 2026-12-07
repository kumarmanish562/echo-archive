package com.echoarchive.discovery.infrastructure.persistence;

import com.echoarchive.discovery.domain.model.DiscoveryEnums.*;
import com.echoarchive.discovery.domain.model.GeographicModels.*;
import com.echoarchive.discovery.domain.model.TimelineAndRelationshipModels.*;
import com.echoarchive.discovery.domain.port.DiscoveryRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

/**
 * PostGIS-backed JDBC persistence repository for Geospatial & Timeline Cultural Discovery.
 * Enforces live organization/collection/record authorization directly inside SQL queries.
 */
@Repository
public class JdbcDiscoveryRepository implements DiscoveryRepository {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    public JdbcDiscoveryRepository(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    @Override
    public GeographicLocation saveLocation(GeographicLocation location) {
        UUID id = location.id() != null ? location.id() : UUID.randomUUID();
        String altJson = toJson(location.alternateNames() != null ? location.alternateNames() : List.of());
        String srcJson = toJson(location.sourceReference() != null ? location.sourceReference() : Map.of());
        String geomExpr = location.longitude() != null && location.latitude() != null
            ? "ST_SetSRID(ST_MakePoint(?, ?), 4326)"
            : (location.geometryWkt() != null ? "ST_GeomFromText(?, 4326)" : "NULL");
        String pubGeomExpr = location.publicLongitude() != null && location.publicLatitude() != null
            ? "ST_SetSRID(ST_MakePoint(?, ?), 4326)"
            : (location.publicGeometryWkt() != null ? "ST_GeomFromText(?, 4326)" : "NULL");

        List<Object> params = new ArrayList<>();
        params.add(id);
        params.add(location.name());
        params.add(location.normalizedName());
        params.add(altJson);
        params.add(location.countryCode());
        params.add(location.administrativeLevel1());
        params.add(location.administrativeLevel2());
        params.add(location.administrativeLevel3());
        params.add(location.locality());
        params.add(location.locationType());
        params.add(location.latitude());
        params.add(location.longitude());
        if (location.longitude() != null && location.latitude() != null) {
            params.add(location.longitude());
            params.add(location.latitude());
        } else if (location.geometryWkt() != null) {
            params.add(location.geometryWkt());
        }
        if (location.publicLongitude() != null && location.publicLatitude() != null) {
            params.add(location.publicLongitude());
            params.add(location.publicLatitude());
        } else if (location.publicGeometryWkt() != null) {
            params.add(location.publicGeometryWkt());
        }
        params.add(location.precision().name());
        params.add(srcJson);
        params.add(location.createdBy());

        String sql = """
            INSERT INTO geographic_locations (
                id, name, normalized_name, alternate_names, country_code,
                administrative_level_1, administrative_level_2, administrative_level_3,
                locality, location_type, latitude, longitude, geometry, public_display_geometry,
                precision, source_reference, created_by
            ) VALUES (
                ?, ?, ?, CAST(? AS jsonb), ?, ?, ?, ?, ?, ?, ?, ?, %s, %s, ?, CAST(? AS jsonb), ?
            )
            ON CONFLICT (id) DO UPDATE SET
                name = EXCLUDED.name,
                normalized_name = EXCLUDED.normalized_name,
                alternate_names = EXCLUDED.alternate_names,
                country_code = EXCLUDED.country_code,
                administrative_level_1 = EXCLUDED.administrative_level_1,
                administrative_level_2 = EXCLUDED.administrative_level_2,
                administrative_level_3 = EXCLUDED.administrative_level_3,
                locality = EXCLUDED.locality,
                location_type = EXCLUDED.location_type,
                latitude = EXCLUDED.latitude,
                longitude = EXCLUDED.longitude,
                geometry = EXCLUDED.geometry,
                public_display_geometry = EXCLUDED.public_display_geometry,
                precision = EXCLUDED.precision,
                source_reference = EXCLUDED.source_reference,
                updated_at = NOW()
            """.formatted(geomExpr, pubGeomExpr);

        jdbc.update(sql, params.toArray());
        return findLocationById(id).orElse(location);
    }

    @Override
    public Optional<GeographicLocation> findLocationById(UUID id) {
        List<GeographicLocation> rows = jdbc.query(
            """
            SELECT id, name, normalized_name, alternate_names::text, country_code,
                   administrative_level_1, administrative_level_2, administrative_level_3,
                   locality, location_type, latitude, longitude,
                   ST_AsText(geometry) AS geom_wkt,
                   ST_Y(ST_Centroid(public_display_geometry)) AS pub_lat,
                   ST_X(ST_Centroid(public_display_geometry)) AS pub_lon,
                   ST_AsText(public_display_geometry) AS pub_geom_wkt,
                   precision, source_reference::text, created_by, created_at, updated_at
            FROM geographic_locations
            WHERE id = ?
            """,
            locationMapper(),
            id
        );
        return rows.stream().findFirst();
    }

    @Override
    public GeographicDisclosurePolicy saveDisclosurePolicy(GeographicDisclosurePolicy policy) {
        UUID id = policy.id() != null ? policy.id() : UUID.randomUUID();
        jdbc.update(
            """
            INSERT INTO geographic_disclosure_policies (
                id, location_id, collection_id, organization_id, visibility, generalization_level,
                minimum_display_scale, reason_code, approved_by, approved_at, expires_at, policy_version
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                visibility = EXCLUDED.visibility,
                generalization_level = EXCLUDED.generalization_level,
                minimum_display_scale = EXCLUDED.minimum_display_scale,
                reason_code = EXCLUDED.reason_code,
                approved_by = EXCLUDED.approved_by,
                approved_at = EXCLUDED.approved_at,
                expires_at = EXCLUDED.expires_at,
                policy_version = geographic_disclosure_policies.policy_version + 1,
                updated_at = NOW()
            """,
            id,
            policy.locationId(),
            policy.collectionId(),
            policy.organizationId(),
            policy.visibility().name(),
            policy.generalizationLevel().name(),
            policy.minimumDisplayScale(),
            policy.reasonCode(),
            policy.approvedBy(),
            toTimestamp(policy.approvedAt()),
            toTimestamp(policy.expiresAt()),
            policy.policyVersion()
        );
        return findPolicyById(id).orElse(policy);
    }

    private Optional<GeographicDisclosurePolicy> findPolicyById(UUID id) {
        return jdbc.query(
            """
            SELECT id, location_id, collection_id, organization_id, visibility, generalization_level,
                   minimum_display_scale, reason_code, approved_by, approved_at, expires_at,
                   policy_version, created_at, updated_at
            FROM geographic_disclosure_policies WHERE id = ?
            """,
            policyMapper(),
            id
        ).stream().findFirst();
    }

    @Override
    public Optional<GeographicDisclosurePolicy> resolveEffectivePolicy(UUID locationId, UUID collectionId, UUID organizationId) {
        // Explicit precedence: collection policy > organization policy > location default (most restrictive tie-break)
        List<GeographicDisclosurePolicy> rows = jdbc.query(
            """
            SELECT id, location_id, collection_id, organization_id, visibility, generalization_level,
                   minimum_display_scale, reason_code, approved_by, approved_at, expires_at,
                   policy_version, created_at, updated_at
            FROM geographic_disclosure_policies
            WHERE location_id = ?
              AND (collection_id = ? OR collection_id IS NULL)
              AND (organization_id = ? OR organization_id IS NULL)
            ORDER BY
              CASE WHEN collection_id IS NOT NULL THEN 0 ELSE 1 END,
              CASE WHEN organization_id IS NOT NULL THEN 0 ELSE 1 END,
              updated_at DESC
            LIMIT 1
            """,
            policyMapper(),
            locationId,
            collectionId,
            organizationId
        );
        return rows.stream().findFirst();
    }

    @Override
    public GeographicAssociation saveGeographicAssociation(GeographicAssociation a) {
        UUID id = a.id() != null ? a.id() : UUID.randomUUID();
        jdbc.update(
            """
            INSERT INTO archive_geographic_associations (
                id, archive_record_id, location_id, region_id, association_type, precision,
                original_place_name, description, source_reference, verification_status,
                is_inferred, created_by, reviewed_by, reviewed_at, version_number
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?, ?, ?, ?, ?, ?)
            ON CONFLICT (archive_record_id, location_id, association_type) DO UPDATE SET
                region_id = EXCLUDED.region_id,
                precision = EXCLUDED.precision,
                original_place_name = EXCLUDED.original_place_name,
                description = EXCLUDED.description,
                source_reference = EXCLUDED.source_reference,
                verification_status = EXCLUDED.verification_status,
                reviewed_by = EXCLUDED.reviewed_by,
                reviewed_at = EXCLUDED.reviewed_at,
                version_number = archive_geographic_associations.version_number + 1,
                updated_at = NOW()
            """,
            id,
            a.archiveRecordId(),
            a.locationId(),
            a.regionId(),
            a.associationType().name(),
            a.precision().name(),
            a.originalPlaceName(),
            a.description(),
            toJson(a.sourceReference()),
            a.verificationStatus().name(),
            a.inferred(),
            a.createdBy(),
            a.reviewedBy(),
            toTimestamp(a.reviewedAt()),
            a.versionNumber()
        );
        return a;
    }

    @Override
    public List<GeographicAssociation> findGeographicAssociationsByRecord(UUID archiveRecordId) {
        return jdbc.query(
            """
            SELECT id, archive_record_id, location_id, region_id, association_type, precision,
                   original_place_name, description, source_reference::text, verification_status,
                   is_inferred, created_by, reviewed_by, reviewed_at, version_number, created_at, updated_at
            FROM archive_geographic_associations
            WHERE archive_record_id = ?
            ORDER BY created_at ASC
            """,
            (rs, idx) -> new GeographicAssociation(
                UUID.fromString(rs.getString("id")),
                UUID.fromString(rs.getString("archive_record_id")),
                UUID.fromString(rs.getString("location_id")),
                toUuid(rs.getString("region_id")),
                GeographicAssociationType.valueOf(rs.getString("association_type")),
                GeographicPrecision.valueOf(rs.getString("precision")),
                rs.getString("original_place_name"),
                rs.getString("description"),
                parseMap(rs.getString("source_reference")),
                ReviewStatus.valueOf(rs.getString("verification_status")),
                rs.getBoolean("is_inferred"),
                toUuid(rs.getString("created_by")),
                toUuid(rs.getString("reviewed_by")),
                toInstant(rs.getTimestamp("reviewed_at")),
                rs.getInt("version_number"),
                toInstant(rs.getTimestamp("created_at")),
                toInstant(rs.getTimestamp("updated_at"))
            ),
            archiveRecordId
        );
    }

    @Override
    public List<AuthorizedMapRecord> findAuthorizedMapRecords(
        ViewerContext viewer,
        BoundingBox bbox,
        UUID regionId,
        List<UUID> categoryIds,
        List<String> languageCodes,
        List<UUID> historicalPeriodIds,
        List<UUID> allowedRecordIds,
        int limit
    ) {
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
            SELECT aga.id AS assoc_id, ar.id AS record_id, ar.title AS record_title,
                   ar.organization_id, ar.collection_id, ar.category_id,
                   ac.name AS category_name, l.code AS language_code,
                   ar.historical_period_id, hp.name AS period_name,
                   aga.association_type, aga.verification_status, aga.original_place_name,
                   gl.id AS loc_id, gl.name AS loc_name, gl.normalized_name, gl.alternate_names::text,
                   gl.country_code, gl.administrative_level_1, gl.administrative_level_2, gl.administrative_level_3,
                   gl.locality, gl.location_type, gl.latitude, gl.longitude,
                   ST_AsText(gl.geometry) AS geom_wkt,
                   ST_Y(ST_Centroid(gl.public_display_geometry)) AS pub_lat,
                   ST_X(ST_Centroid(gl.public_display_geometry)) AS pub_lon,
                   ST_AsText(gl.public_display_geometry) AS pub_geom_wkt,
                   gl.precision, gl.source_reference::text AS loc_src, gl.created_by AS loc_created_by,
                   gl.created_at AS loc_created_at, gl.updated_at AS loc_updated_at
            FROM archive_geographic_associations aga
            JOIN archive_records ar ON ar.id = aga.archive_record_id
            JOIN geographic_locations gl ON gl.id = aga.location_id
            LEFT JOIN collections col ON col.id = ar.collection_id
            LEFT JOIN archive_categories ac ON ac.id = ar.category_id
            LEFT JOIN languages l ON l.id = ar.primary_language_id
            LEFT JOIN historical_periods hp ON hp.id = ar.historical_period_id
            WHERE 1=1
            """);

        appendArchiveRecordAuthorizationPredicate(sql, viewer, params);

        if (bbox != null) {
            if (!bbox.crossesAntimeridian()) {
                sql.append(" AND (ST_Intersects(COALESCE(gl.public_display_geometry, gl.geometry), ST_MakeEnvelope(?, ?, ?, ?, 4326)) OR ST_Intersects(gl.geometry, ST_MakeEnvelope(?, ?, ?, ?, 4326))) ");
                params.add(bbox.west()); params.add(bbox.south()); params.add(bbox.east()); params.add(bbox.north());
                params.add(bbox.west()); params.add(bbox.south()); params.add(bbox.east()); params.add(bbox.north());
            } else {
                sql.append(" AND (ST_Intersects(COALESCE(gl.public_display_geometry, gl.geometry), ST_MakeEnvelope(?, ?, 180.0, ?, 4326)) OR ST_Intersects(COALESCE(gl.public_display_geometry, gl.geometry), ST_MakeEnvelope(-180.0, ?, ?, ?, 4326))) ");
                params.add(bbox.west()); params.add(bbox.south()); params.add(bbox.north());
                params.add(bbox.south()); params.add(bbox.east()); params.add(bbox.north());
            }
        }
        if (regionId != null) {
            sql.append("""
                 AND (aga.region_id = ? OR EXISTS (
                     SELECT 1 FROM geographic_regions gr
                     WHERE gr.id = ? AND gr.boundary_geometry IS NOT NULL AND ST_Intersects(gl.geometry, gr.boundary_geometry)
                 ))
                """);
            params.add(regionId);
            params.add(regionId);
        }
        appendCommonArchiveFilters(sql, params, categoryIds, languageCodes, historicalPeriodIds, allowedRecordIds);
        sql.append(" ORDER BY ar.updated_at DESC LIMIT ?");
        params.add(limit);

        return jdbc.query(sql.toString(), (rs, idx) -> {
            UUID locId = UUID.fromString(rs.getString("loc_id"));
            UUID colId = toUuid(rs.getString("collection_id"));
            UUID orgId = UUID.fromString(rs.getString("organization_id"));
            GeographicLocation loc = new GeographicLocation(
                locId,
                rs.getString("loc_name"),
                rs.getString("normalized_name"),
                parseList(rs.getString("alternate_names")),
                rs.getString("country_code"),
                rs.getString("administrative_level_1"),
                rs.getString("administrative_level_2"),
                rs.getString("administrative_level_3"),
                rs.getString("locality"),
                rs.getString("location_type"),
                getNullableDouble(rs, "latitude"),
                getNullableDouble(rs, "longitude"),
                rs.getString("geom_wkt"),
                getNullableDouble(rs, "pub_lat"),
                getNullableDouble(rs, "pub_lon"),
                rs.getString("pub_geom_wkt"),
                GeographicPrecision.valueOf(rs.getString("precision")),
                parseMap(rs.getString("loc_src")),
                toUuid(rs.getString("loc_created_by")),
                toInstant(rs.getTimestamp("loc_created_at")),
                toInstant(rs.getTimestamp("loc_updated_at"))
            );
            GeographicDisclosurePolicy policy = resolveEffectivePolicy(locId, colId, orgId).orElse(null);
            return new AuthorizedMapRecord(
                UUID.fromString(rs.getString("assoc_id")),
                UUID.fromString(rs.getString("record_id")),
                rs.getString("record_title"),
                orgId,
                colId,
                toUuid(rs.getString("category_id")),
                rs.getString("category_name"),
                rs.getString("language_code"),
                toUuid(rs.getString("historical_period_id")),
                rs.getString("period_name"),
                GeographicAssociationType.valueOf(rs.getString("association_type")),
                ReviewStatus.valueOf(rs.getString("verification_status")),
                rs.getString("original_place_name"),
                loc,
                policy
            );
        }, params.toArray());
    }

    @Override
    public GeographicRegion saveRegion(GeographicRegion region) {
        UUID id = region.id() != null ? region.id() : UUID.randomUUID();
        String boundaryExpr = region.boundaryGeometryWkt() != null ? "ST_GeomFromText(?, 4326)" : "NULL";
        List<Object> params = new ArrayList<>();
        params.add(id);
        params.add(region.name());
        params.add(region.normalizedName());
        params.add(region.regionCode());
        params.add(region.regionType().name());
        params.add(region.parentRegionId());
        params.add(region.countryCode());
        params.add(region.centroidLat());
        params.add(region.centroidLon());
        if (region.boundaryGeometryWkt() != null) {
            params.add(region.boundaryGeometryWkt());
        }
        params.add(region.validFromYear());
        params.add(region.validToYear());
        params.add(region.historical());
        params.add(region.description());
        params.add(toJson(region.sourceReference()));

        String sql = """
            INSERT INTO geographic_regions (
                id, name, normalized_name, region_code, region_type, parent_region_id,
                country_code, centroid_lat, centroid_lon, boundary_geometry,
                valid_from_year, valid_to_year, is_historical, description, source_reference
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, %s, ?, ?, ?, ?, CAST(? AS jsonb))
            ON CONFLICT (id) DO UPDATE SET
                name = EXCLUDED.name,
                normalized_name = EXCLUDED.normalized_name,
                description = EXCLUDED.description,
                updated_at = NOW()
            """.formatted(boundaryExpr);
        jdbc.update(sql, params.toArray());
        return findRegionById(id).orElse(region);
    }

    @Override
    public Optional<GeographicRegion> findRegionById(UUID regionId) {
        return jdbc.query(
            """
            SELECT id, name, normalized_name, region_code, region_type, parent_region_id,
                   country_code, centroid_lat, centroid_lon, ST_AsText(boundary_geometry) AS boundary_wkt,
                   valid_from_year, valid_to_year, is_historical, description, source_reference::text,
                   created_at, updated_at
            FROM geographic_regions WHERE id = ?
            """,
            regionMapper(),
            regionId
        ).stream().findFirst();
    }

    @Override
    public List<GeographicRegion> findRegions(RegionType regionType, UUID parentRegionId, String countryCode, String query, int limit) {
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
            SELECT gr.id, gr.name, gr.normalized_name, gr.region_code, gr.region_type, gr.parent_region_id,
                   gr.country_code, gr.centroid_lat, gr.centroid_lon, ST_AsText(gr.boundary_geometry) AS boundary_wkt,
                   gr.valid_from_year, gr.valid_to_year, gr.is_historical, gr.description, gr.source_reference::text,
                   gr.created_at, gr.updated_at
            FROM geographic_regions gr
            WHERE 1=1
            """);
        if (regionType != null) {
            sql.append(" AND gr.region_type = ?");
            params.add(regionType.name());
        }
        if (parentRegionId != null) {
            sql.append(" AND gr.parent_region_id = ?");
            params.add(parentRegionId);
        }
        if (countryCode != null && !countryCode.isBlank()) {
            sql.append(" AND gr.country_code = ?");
            params.add(countryCode.trim().toUpperCase(Locale.ROOT));
        }
        if (query != null && !query.isBlank()) {
            String like = "%" + query + "%";
            sql.append("""
                 AND (gr.normalized_name LIKE ? OR EXISTS (
                     SELECT 1 FROM geographic_name_variants gnv
                     WHERE gnv.region_id = gr.id AND gnv.normalized_name LIKE ?
                 ))
                """);
            params.add(like);
            params.add(like);
        }
        sql.append(" ORDER BY gr.region_type ASC, gr.name ASC LIMIT ?");
        params.add(limit);
        return jdbc.query(sql.toString(), regionMapper(), params.toArray());
    }

    @Override
    public GeographicNameVariant saveNameVariant(GeographicNameVariant v) {
        UUID id = v.id() != null ? v.id() : UUID.randomUUID();
        jdbc.update(
            """
            INSERT INTO geographic_name_variants (
                id, location_id, region_id, name, normalized_name,
                language_code, script_code, name_type, valid_from_year, valid_to_year, source_reference
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb))
            """,
            id, v.locationId(), v.regionId(), v.name(), v.normalizedName(),
            v.languageCode(), v.scriptCode(), v.nameType().name(),
            v.validFromYear(), v.validToYear(), toJson(v.sourceReference())
        );
        return v;
    }

    @Override
    public List<GeographicNameVariant> searchPlaceSuggestions(String query, int limit) {
        String like = "%" + query + "%";
        return jdbc.query(
            """
            SELECT id, location_id, region_id, name, normalized_name,
                   language_code, script_code, name_type, valid_from_year, valid_to_year, source_reference::text
            FROM geographic_name_variants
            WHERE normalized_name LIKE ?
            ORDER BY name ASC
            LIMIT ?
            """,
            (rs, idx) -> new GeographicNameVariant(
                UUID.fromString(rs.getString("id")),
                toUuid(rs.getString("location_id")),
                toUuid(rs.getString("region_id")),
                rs.getString("name"),
                rs.getString("normalized_name"),
                rs.getString("language_code"),
                rs.getString("script_code"),
                NameVariantType.valueOf(rs.getString("name_type")),
                getNullableInt(rs, "valid_from_year"),
                getNullableInt(rs, "valid_to_year"),
                parseMap(rs.getString("source_reference"))
            ),
            like, limit
        );
    }

    @Override
    public RegionSummary computeRegionSummary(ViewerContext viewer, UUID regionId) {
        GeographicRegion region = findRegionById(regionId).orElse(null);
        if (region == null) {
            return null;
        }
        String parentName = null;
        if (region.parentRegionId() != null) {
            parentName = findRegionById(region.parentRegionId()).map(GeographicRegion::name).orElse(null);
        }

        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
            SELECT COUNT(DISTINCT ar.id) AS rec_cnt,
                   COUNT(DISTINCT ar.collection_id) AS col_cnt
            FROM archive_geographic_associations aga
            JOIN archive_records ar ON ar.id = aga.archive_record_id
            LEFT JOIN collections col ON col.id = ar.collection_id
            LEFT JOIN geographic_locations gl ON gl.id = aga.location_id
            WHERE (aga.region_id = ? OR EXISTS (
                SELECT 1 FROM geographic_regions gr
                WHERE gr.id = ? AND gr.boundary_geometry IS NOT NULL AND ST_Intersects(gl.geometry, gr.boundary_geometry)
            ))
            """);
        params.add(regionId);
        params.add(regionId);
        appendArchiveRecordAuthorizationPredicate(sql, viewer, params);

        long[] counts = jdbc.queryForObject(sql.toString(), (rs, idx) -> new long[] {
            rs.getLong("rec_cnt"), rs.getLong("col_cnt")
        }, params.toArray());

        List<Object> catParams = new ArrayList<>();
        StringBuilder catSql = new StringBuilder("""
            SELECT DISTINCT ac.name FROM archive_geographic_associations aga
            JOIN archive_records ar ON ar.id = aga.archive_record_id
            JOIN archive_categories ac ON ac.id = ar.category_id
            LEFT JOIN collections col ON col.id = ar.collection_id
            WHERE aga.region_id = ?
            """);
        catParams.add(regionId);
        appendArchiveRecordAuthorizationPredicate(catSql, viewer, catParams);
        List<String> categories = jdbc.queryForList(catSql.toString(), String.class, catParams.toArray());

        List<Object> langParams = new ArrayList<>();
        StringBuilder langSql = new StringBuilder("""
            SELECT DISTINCT l.code FROM archive_geographic_associations aga
            JOIN archive_records ar ON ar.id = aga.archive_record_id
            JOIN languages l ON l.id = ar.primary_language_id
            LEFT JOIN collections col ON col.id = ar.collection_id
            WHERE aga.region_id = ?
            """);
        langParams.add(regionId);
        appendArchiveRecordAuthorizationPredicate(langSql, viewer, langParams);
        List<String> languages = jdbc.queryForList(langSql.toString(), String.class, langParams.toArray());

        List<Object> periodParams = new ArrayList<>();
        StringBuilder periodSql = new StringBuilder("""
            SELECT DISTINCT hp.name FROM archive_geographic_associations aga
            JOIN archive_records ar ON ar.id = aga.archive_record_id
            JOIN historical_periods hp ON hp.id = ar.historical_period_id
            LEFT JOIN collections col ON col.id = ar.collection_id
            WHERE aga.region_id = ?
            """);
        periodParams.add(regionId);
        appendArchiveRecordAuthorizationPredicate(periodSql, viewer, periodParams);
        List<String> periods = jdbc.queryForList(periodSql.toString(), String.class, periodParams.toArray());

        return new RegionSummary(
            region.id(),
            region.name(),
            region.regionType(),
            region.parentRegionId(),
            parentName,
            region.countryCode(),
            region.historical(),
            region.validFromYear(),
            region.validToYear(),
            counts != null ? counts[0] : 0L,
            counts != null ? counts[1] : 0L,
            categories,
            languages,
            periods,
            region.centroidLon(),
            region.centroidLat()
        );
    }

    @Override
    public HistoricalEvent saveHistoricalEvent(HistoricalEvent event) {
        UUID id = event.id() != null ? event.id() : UUID.randomUUID();
        jdbc.update(
            """
            INSERT INTO historical_events (
                id, title, description, date_type, date_precision,
                start_date, end_date, start_year, end_year, approximate_year, sort_year,
                calendar_system, display_date, historical_period_id, uncertainty_explanation, created_by
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            id, event.title(), event.description(), event.dateType().name(), event.datePrecision().name(),
            event.startDate(), event.endDate(), event.startYear(), event.endYear(), event.approximateYear(),
            event.sortYear(), event.calendarSystem().name(), event.displayDate(), event.historicalPeriodId(),
            event.uncertaintyExplanation(), event.createdBy()
        );
        return findHistoricalEventById(id).orElse(event);
    }

    @Override
    public Optional<HistoricalEvent> findHistoricalEventById(UUID eventId) {
        return jdbc.query(
            """
            SELECT he.id, he.title, he.description, he.date_type, he.date_precision,
                   he.start_date, he.end_date, he.start_year, he.end_year, he.approximate_year,
                   he.sort_year, he.calendar_system, he.display_date, he.historical_period_id,
                   hp.name AS period_name, he.uncertainty_explanation, he.created_by, he.created_at, he.updated_at
            FROM historical_events he
            LEFT JOIN historical_periods hp ON hp.id = he.historical_period_id
            WHERE he.id = ?
            """,
            (rs, idx) -> new HistoricalEvent(
                UUID.fromString(rs.getString("id")),
                rs.getString("title"),
                rs.getString("description"),
                DateType.valueOf(rs.getString("date_type")),
                DatePrecision.valueOf(rs.getString("date_precision")),
                toLocalDate(rs.getDate("start_date")),
                toLocalDate(rs.getDate("end_date")),
                getNullableInt(rs, "start_year"),
                getNullableInt(rs, "end_year"),
                getNullableInt(rs, "approximate_year"),
                getNullableDouble(rs, "sort_year"),
                CalendarSystem.valueOf(rs.getString("calendar_system")),
                rs.getString("display_date"),
                toUuid(rs.getString("historical_period_id")),
                rs.getString("period_name"),
                rs.getString("uncertainty_explanation"),
                toUuid(rs.getString("created_by")),
                toInstant(rs.getTimestamp("created_at")),
                toInstant(rs.getTimestamp("updated_at"))
            ),
            eventId
        ).stream().findFirst();
    }

    @Override
    public TemporalAssociation saveTemporalAssociation(TemporalAssociation a) {
        UUID id = a.id() != null ? a.id() : UUID.randomUUID();
        jdbc.update(
            """
            INSERT INTO archive_temporal_associations (
                id, archive_record_id, historical_event_id, association_type,
                source_reference, verification_status, is_inferred, created_by
            ) VALUES (?, ?, ?, ?, CAST(? AS jsonb), ?, ?, ?)
            ON CONFLICT (archive_record_id, historical_event_id, association_type) DO NOTHING
            """,
            id, a.archiveRecordId(), a.historicalEventId(), a.associationType().name(),
            toJson(a.sourceReference()), a.verificationStatus().name(), a.inferred(), a.createdBy()
        );
        return a;
    }

    @Override
    public List<TimelineEntry> findAuthorizedTimelineEntries(
        ViewerContext viewer,
        Integer fromYear,
        Integer toYear,
        List<DateType> dateTypes,
        List<DatePrecision> datePrecisions,
        UUID regionId,
        List<UUID> categoryIds,
        List<String> languageCodes,
        List<UUID> historicalPeriodIds,
        UUID archiveRecordId,
        List<UUID> allowedRecordIds,
        int offset,
        int limit
    ) {
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
            SELECT he.id AS event_id, ar.id AS record_id, ar.title AS record_title,
                   ar.organization_id, ar.collection_id, ac.name AS category_name, l.code AS language_code,
                   he.title, he.description, he.date_type, he.date_precision,
                   he.start_date, he.end_date, he.start_year, he.end_year, he.approximate_year, he.sort_year,
                   he.calendar_system, he.display_date, he.historical_period_id, hp.name AS period_name,
                   he.uncertainty_explanation, ata.verification_status, ata.is_inferred, ata.source_reference::text,
                   (SELECT aga.location_id FROM archive_geographic_associations aga
                    WHERE aga.archive_record_id = ar.id ORDER BY aga.created_at ASC LIMIT 1) AS primary_loc_id,
                   (SELECT gl.name FROM archive_geographic_associations aga
                    JOIN geographic_locations gl ON gl.id = aga.location_id
                    WHERE aga.archive_record_id = ar.id ORDER BY aga.created_at ASC LIMIT 1) AS primary_loc_name
            FROM archive_temporal_associations ata
            JOIN historical_events he ON he.id = ata.historical_event_id
            JOIN archive_records ar ON ar.id = ata.archive_record_id
            LEFT JOIN collections col ON col.id = ar.collection_id
            LEFT JOIN archive_categories ac ON ac.id = ar.category_id
            LEFT JOIN languages l ON l.id = ar.primary_language_id
            LEFT JOIN historical_periods hp ON hp.id = COALESCE(he.historical_period_id, ar.historical_period_id)
            WHERE 1=1
            """);

        appendArchiveRecordAuthorizationPredicate(sql, viewer, params);

        if (archiveRecordId != null) {
            sql.append(" AND ar.id = ?");
            params.add(archiveRecordId);
        }
        if (dateTypes != null && !dateTypes.isEmpty()) {
            appendInClause(sql, params, "he.date_type", dateTypes.stream().map(Enum::name).toList());
        }
        if (datePrecisions != null && !datePrecisions.isEmpty()) {
            appendInClause(sql, params, "he.date_precision", datePrecisions.stream().map(Enum::name).toList());
        }
        if (regionId != null) {
            sql.append("""
                 AND EXISTS (
                     SELECT 1 FROM archive_geographic_associations aga
                     WHERE aga.archive_record_id = ar.id AND aga.region_id = ?
                 )
                """);
            params.add(regionId);
        }
        if (fromYear != null || toYear != null) {
            // Coarse SQL bounding filter before exact interval intersection in HistoricalDateService
            sql.append(" AND he.date_precision <> 'UNKNOWN'");
        }
        appendCommonArchiveFilters(sql, params, categoryIds, languageCodes, historicalPeriodIds, allowedRecordIds);

        sql.append(" ORDER BY he.sort_year ASC NULLS LAST, he.created_at ASC OFFSET ? LIMIT ?");
        params.add(offset);
        params.add(limit);

        return jdbc.query(sql.toString(), (rs, idx) -> new TimelineEntry(
            UUID.fromString(rs.getString("event_id")),
            UUID.fromString(rs.getString("record_id")),
            rs.getString("record_title"),
            UUID.fromString(rs.getString("organization_id")),
            toUuid(rs.getString("collection_id")),
            rs.getString("category_name"),
            rs.getString("language_code"),
            rs.getString("title"),
            rs.getString("description"),
            DateType.valueOf(rs.getString("date_type")),
            DatePrecision.valueOf(rs.getString("date_precision")),
            toLocalDate(rs.getDate("start_date")),
            toLocalDate(rs.getDate("end_date")),
            getNullableInt(rs, "start_year"),
            getNullableInt(rs, "end_year"),
            getNullableInt(rs, "approximate_year"),
            getNullableDouble(rs, "sort_year"),
            CalendarSystem.valueOf(rs.getString("calendar_system")),
            rs.getString("display_date"),
            toUuid(rs.getString("historical_period_id")),
            rs.getString("period_name"),
            rs.getString("uncertainty_explanation"),
            ReviewStatus.valueOf(rs.getString("verification_status")),
            rs.getBoolean("is_inferred"),
            parseMap(rs.getString("source_reference")),
            toUuid(rs.getString("primary_loc_id")),
            rs.getString("primary_loc_name"),
            null,
            null,
            false
        ), params.toArray());
    }

    @Override
    public List<HistoricalPeriodSummary> summarizeHistoricalPeriods(ViewerContext viewer) {
        List<Object> params = new ArrayList<>();
        StringBuilder authFilter = new StringBuilder();
        appendArchiveRecordAuthorizationPredicate(authFilter, viewer, params);

        String sql = """
            SELECT hp.id, hp.name, hp.description, hp.start_year, hp.end_year, hp.date_precision, hp.region,
                   COUNT(DISTINCT ar.id) AS rec_cnt,
                   COUNT(DISTINCT he.id) AS event_cnt,
                   COUNT(DISTINCT CASE WHEN he.date_precision = 'EXACT' THEN he.id END) AS exact_cnt,
                   COUNT(DISTINCT CASE WHEN he.date_precision <> 'EXACT' THEN he.id END) AS approx_cnt
            FROM historical_periods hp
            LEFT JOIN historical_events he ON he.historical_period_id = hp.id
            LEFT JOIN archive_temporal_associations ata ON ata.historical_event_id = he.id
            LEFT JOIN archive_records ar ON (ar.id = ata.archive_record_id OR ar.historical_period_id = hp.id)
            LEFT JOIN collections col ON col.id = ar.collection_id
            WHERE (ar.id IS NULL OR (1=1 %s))
            GROUP BY hp.id, hp.name, hp.description, hp.start_year, hp.end_year, hp.date_precision, hp.region
            ORDER BY hp.start_year ASC NULLS LAST, hp.name ASC
            """.formatted(authFilter.toString());

        return jdbc.query(sql, (rs, idx) -> new HistoricalPeriodSummary(
            UUID.fromString(rs.getString("id")),
            rs.getString("name"),
            rs.getString("description"),
            getNullableInt(rs, "start_year"),
            getNullableInt(rs, "end_year"),
            rs.getString("date_precision"),
            rs.getString("region"),
            rs.getLong("rec_cnt"),
            rs.getLong("event_cnt"),
            rs.getLong("exact_cnt"),
            rs.getLong("approx_cnt")
        ), params.toArray());
    }

    @Override
    public CulturalRelationship saveRelationship(CulturalRelationship rel) {
        UUID id = rel.id() != null ? rel.id() : UUID.randomUUID();
        jdbc.update(
            """
            INSERT INTO cultural_relationships (
                id, source_record_id, target_record_id, relationship_type, description,
                status, created_by, reviewed_by, reviewed_at, review_notes
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                status = EXCLUDED.status,
                reviewed_by = EXCLUDED.reviewed_by,
                reviewed_at = EXCLUDED.reviewed_at,
                review_notes = EXCLUDED.review_notes,
                updated_at = NOW()
            """,
            id, rel.sourceRecordId(), rel.targetRecordId(), rel.relationshipType().name(),
            rel.description(), rel.status().name(), rel.createdBy(), rel.reviewedBy(),
            toTimestamp(rel.reviewedAt()), rel.reviewNotes()
        );

        if (rel.evidence() != null) {
            for (CulturalRelationshipEvidence ev : rel.evidence()) {
                jdbc.update(
                    """
                    INSERT INTO cultural_relationship_evidence (
                        id, relationship_id, source_record_id, knowledge_document_id, knowledge_chunk_id, source_reference
                    ) VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb))
                    ON CONFLICT (id) DO NOTHING
                    """,
                    ev.id() != null ? ev.id() : UUID.randomUUID(),
                    id,
                    ev.sourceRecordId(),
                    ev.knowledgeDocumentId(),
                    ev.knowledgeChunkId(),
                    toJson(ev.sourceReference())
                );
            }
        }
        return findRelationshipById(id).orElse(rel);
    }

    @Override
    public Optional<CulturalRelationship> findRelationshipById(UUID relationshipId) {
        List<CulturalRelationship> rows = jdbc.query(
            """
            SELECT cr.id, cr.source_record_id, s.title AS source_title,
                   cr.target_record_id, t.title AS target_title,
                   cr.relationship_type, cr.description, cr.status,
                   cr.created_by, cr.reviewed_by, cr.reviewed_at, cr.review_notes,
                   cr.created_at, cr.updated_at
            FROM cultural_relationships cr
            LEFT JOIN archive_records s ON s.id = cr.source_record_id
            LEFT JOIN archive_records t ON t.id = cr.target_record_id
            WHERE cr.id = ?
            """,
            relationshipMapper(),
            relationshipId
        );
        return rows.stream().findFirst();
    }

    @Override
    public List<CulturalRelationship> findAuthorizedRelationshipsForRecord(ViewerContext viewer, UUID recordId) {
        List<Object> params = new ArrayList<>();
        params.add(recordId);
        params.add(recordId);
        StringBuilder targetAuth = new StringBuilder();
        appendArchiveRecordAuthorizationPredicate(targetAuth, viewer, params);

        String sql = """
            SELECT cr.id, cr.source_record_id, s.title AS source_title,
                   cr.target_record_id, t.title AS target_title,
                   cr.relationship_type, cr.description, cr.status,
                   cr.created_by, cr.reviewed_by, cr.reviewed_at, cr.review_notes,
                   cr.created_at, cr.updated_at
            FROM cultural_relationships cr
            JOIN archive_records s ON s.id = cr.source_record_id
            JOIN archive_records ar ON ar.id = cr.target_record_id
            LEFT JOIN collections col ON col.id = ar.collection_id
            JOIN archive_records t ON t.id = cr.target_record_id
            WHERE (cr.source_record_id = ? OR cr.target_record_id = ?)
            %s
            ORDER BY cr.created_at DESC
            """.formatted(targetAuth.toString());

        return jdbc.query(sql, relationshipMapper(), params.toArray());
    }

    @Override
    public SavedDiscoveryView saveSavedView(SavedDiscoveryView view) {
        UUID id = view.id() != null ? view.id() : UUID.randomUUID();
        jdbc.update(
            """
            INSERT INTO discovery_saved_views (id, user_id, name, description, filter_state, viewport)
            VALUES (?, ?, ?, ?, CAST(? AS jsonb), CAST(? AS jsonb))
            ON CONFLICT (id) DO UPDATE SET
                name = EXCLUDED.name,
                description = EXCLUDED.description,
                filter_state = EXCLUDED.filter_state,
                viewport = EXCLUDED.viewport,
                updated_at = NOW()
            """,
            id, view.userId(), view.name(), view.description(),
            toJson(view.filterState()), toJson(view.viewport())
        );
        return findSavedViewById(id).orElse(view);
    }

    @Override
    public Optional<SavedDiscoveryView> findSavedViewById(UUID viewId) {
        return jdbc.query(
            """
            SELECT id, user_id, name, description, filter_state::text, viewport::text, created_at, updated_at
            FROM discovery_saved_views WHERE id = ?
            """,
            savedViewMapper(),
            viewId
        ).stream().findFirst();
    }

    @Override
    public List<SavedDiscoveryView> findSavedViewsByUser(UUID userId) {
        return jdbc.query(
            """
            SELECT id, user_id, name, description, filter_state::text, viewport::text, created_at, updated_at
            FROM discovery_saved_views WHERE user_id = ?
            ORDER BY updated_at DESC
            """,
            savedViewMapper(),
            userId
        );
    }

    @Override
    public void deleteSavedView(UUID viewId, UUID userId) {
        jdbc.update("DELETE FROM discovery_saved_views WHERE id = ? AND user_id = ?", viewId, userId);
    }

    @Override
    public void recordUsageEvent(UUID userId, String eventType, UUID regionId, UUID periodId, long durationMs, int resultCount) {
        jdbc.update(
            """
            INSERT INTO discovery_usage_events (id, user_id, event_type, region_id, historical_period_id, duration_ms, result_count)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """,
            UUID.randomUUID(), userId, eventType, regionId, periodId, durationMs, resultCount
        );
    }

    @Override
    public void recordAuditLog(UUID organizationId, UUID actorId, String action, String targetType, UUID targetId, String metadataJson) {
        jdbc.update(
            """
            INSERT INTO audit_logs (id, organization_id, actor_user_id, action, target_type, target_id, metadata)
            VALUES (?, ?, ?, ?, ?, ?, CAST(? AS jsonb))
            """,
            UUID.randomUUID(), organizationId, actorId, action, targetType, targetId,
            metadataJson != null ? metadataJson : "{}"
        );
    }

    private void appendArchiveRecordAuthorizationPredicate(StringBuilder sql, ViewerContext viewer, List<Object> params) {
        sql.append(" AND (col.id IS NULL OR col.status NOT IN ('DELETED', 'ARCHIVED')) ");
        sql.append(" AND ar.status = 'PUBLISHED' ");

        if (viewer != null && viewer.platformAdmin()) {
            return;
        }
        if (viewer == null || viewer.userId() == null) {
            sql.append(" AND COALESCE(ar.visibility, 'PUBLIC') = 'PUBLIC' ");
            sql.append(" AND (col.id IS NULL OR COALESCE(col.visibility, 'PUBLIC') = 'PUBLIC') ");
            return;
        }
        UUID userId = viewer.userId();
        sql.append("""
             AND (
                 (
                     COALESCE(ar.visibility, 'PUBLIC') = 'PUBLIC'
                     AND (col.id IS NULL OR COALESCE(col.visibility, 'PUBLIC') = 'PUBLIC')
                 )
                 OR (
                     COALESCE(ar.visibility, 'ORGANIZATION') = 'ORGANIZATION'
                     AND (col.id IS NULL OR COALESCE(col.visibility, 'ORGANIZATION') IN ('PUBLIC', 'ORGANIZATION'))
                     AND EXISTS (
                         SELECT 1 FROM organization_memberships om
                         WHERE om.organization_id = ar.organization_id
                           AND om.user_id = ?
                           AND om.status = 'ACTIVE'
                     )
                 )
                 OR EXISTS (
                     SELECT 1 FROM organization_memberships om
                     JOIN roles r ON r.id = om.role_id
                     WHERE om.organization_id = ar.organization_id
                       AND om.user_id = ?
                       AND om.status = 'ACTIVE'
                       AND r.code IN ('OWNER', 'ORG_ADMIN', 'ARCHIVE_MANAGER')
                 )
                 OR (
                     ar.collection_id IS NOT NULL AND EXISTS (
                         SELECT 1 FROM collection_permissions cp
                         WHERE cp.collection_id = ar.collection_id
                           AND cp.principal_type = 'USER'
                           AND cp.principal_id = ?
                           AND cp.permission IN ('COLLECTION_VIEW', 'COLLECTION_UPDATE', 'COLLECTION_REVIEW_RECORD')
                     )
                 )
             )
            """);
        params.add(userId);
        params.add(userId);
        params.add(userId);
    }

    private void appendCommonArchiveFilters(
        StringBuilder sql,
        List<Object> params,
        List<UUID> categoryIds,
        List<String> languageCodes,
        List<UUID> historicalPeriodIds,
        List<UUID> allowedRecordIds
    ) {
        if (categoryIds != null && !categoryIds.isEmpty()) {
            appendUuidInClause(sql, params, "ar.category_id", categoryIds);
        }
        if (languageCodes != null && !languageCodes.isEmpty()) {
            appendInClause(sql, params, "l.code", languageCodes);
        }
        if (historicalPeriodIds != null && !historicalPeriodIds.isEmpty()) {
            appendUuidInClause(sql, params, "ar.historical_period_id", historicalPeriodIds);
        }
        if (allowedRecordIds != null) {
            if (allowedRecordIds.isEmpty()) {
                sql.append(" AND 1=0 ");
            } else {
                appendUuidInClause(sql, params, "ar.id", allowedRecordIds);
            }
        }
    }

    private void appendInClause(StringBuilder sql, List<Object> params, String column, List<String> values) {
        sql.append(" AND ").append(column).append(" IN (");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) sql.append(',');
            sql.append('?');
            params.add(values.get(i));
        }
        sql.append(')');
    }

    private void appendUuidInClause(StringBuilder sql, List<Object> params, String column, List<UUID> values) {
        sql.append(" AND ").append(column).append(" IN (");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) sql.append(',');
            sql.append('?');
            params.add(values.get(i));
        }
        sql.append(')');
    }

    private RowMapper<GeographicLocation> locationMapper() {
        return (rs, idx) -> new GeographicLocation(
            UUID.fromString(rs.getString("id")),
            rs.getString("name"),
            rs.getString("normalized_name"),
            parseList(rs.getString("alternate_names")),
            rs.getString("country_code"),
            rs.getString("administrative_level_1"),
            rs.getString("administrative_level_2"),
            rs.getString("administrative_level_3"),
            rs.getString("locality"),
            rs.getString("location_type"),
            getNullableDouble(rs, "latitude"),
            getNullableDouble(rs, "longitude"),
            rs.getString("geom_wkt"),
            getNullableDouble(rs, "pub_lat"),
            getNullableDouble(rs, "pub_lon"),
            rs.getString("pub_geom_wkt"),
            GeographicPrecision.valueOf(rs.getString("precision")),
            parseMap(rs.getString("source_reference")),
            toUuid(rs.getString("created_by")),
            toInstant(rs.getTimestamp("created_at")),
            toInstant(rs.getTimestamp("updated_at"))
        );
    }

    private RowMapper<GeographicDisclosurePolicy> policyMapper() {
        return (rs, idx) -> new GeographicDisclosurePolicy(
            UUID.fromString(rs.getString("id")),
            UUID.fromString(rs.getString("location_id")),
            toUuid(rs.getString("collection_id")),
            toUuid(rs.getString("organization_id")),
            LocationVisibility.valueOf(rs.getString("visibility")),
            GeneralizationLevel.valueOf(rs.getString("generalization_level")),
            getNullableInt(rs, "minimum_display_scale"),
            rs.getString("reason_code"),
            toUuid(rs.getString("approved_by")),
            toInstant(rs.getTimestamp("approved_at")),
            toInstant(rs.getTimestamp("expires_at")),
            rs.getInt("policy_version"),
            toInstant(rs.getTimestamp("created_at")),
            toInstant(rs.getTimestamp("updated_at"))
        );
    }

    private RowMapper<GeographicRegion> regionMapper() {
        return (rs, idx) -> new GeographicRegion(
            UUID.fromString(rs.getString("id")),
            rs.getString("name"),
            rs.getString("normalized_name"),
            rs.getString("region_code"),
            RegionType.valueOf(rs.getString("region_type")),
            toUuid(rs.getString("parent_region_id")),
            rs.getString("country_code"),
            getNullableDouble(rs, "centroid_lat"),
            getNullableDouble(rs, "centroid_lon"),
            rs.getString("boundary_wkt"),
            getNullableInt(rs, "valid_from_year"),
            getNullableInt(rs, "valid_to_year"),
            rs.getBoolean("is_historical"),
            rs.getString("description"),
            parseMap(rs.getString("source_reference")),
            toInstant(rs.getTimestamp("created_at")),
            toInstant(rs.getTimestamp("updated_at"))
        );
    }

    private RowMapper<CulturalRelationship> relationshipMapper() {
        return (rs, idx) -> {
            UUID relId = UUID.fromString(rs.getString("id"));
            List<CulturalRelationshipEvidence> ev = jdbc.query(
                """
                SELECT id, relationship_id, source_record_id, knowledge_document_id, knowledge_chunk_id,
                       source_reference::text, created_at
                FROM cultural_relationship_evidence WHERE relationship_id = ? ORDER BY created_at ASC
                """,
                (ers, eidx) -> new CulturalRelationshipEvidence(
                    UUID.fromString(ers.getString("id")),
                    UUID.fromString(ers.getString("relationship_id")),
                    toUuid(ers.getString("source_record_id")),
                    toUuid(ers.getString("knowledge_document_id")),
                    toUuid(ers.getString("knowledge_chunk_id")),
                    parseMap(ers.getString("source_reference")),
                    toInstant(ers.getTimestamp("created_at"))
                ),
                relId
            );
            return new CulturalRelationship(
                relId,
                UUID.fromString(rs.getString("source_record_id")),
                rs.getString("source_title"),
                UUID.fromString(rs.getString("target_record_id")),
                rs.getString("target_title"),
                CulturalRelationshipType.valueOf(rs.getString("relationship_type")),
                rs.getString("description"),
                ReviewStatus.valueOf(rs.getString("status")),
                toUuid(rs.getString("created_by")),
                toUuid(rs.getString("reviewed_by")),
                toInstant(rs.getTimestamp("reviewed_at")),
                rs.getString("review_notes"),
                ev,
                toInstant(rs.getTimestamp("created_at")),
                toInstant(rs.getTimestamp("updated_at"))
            );
        };
    }

    private RowMapper<SavedDiscoveryView> savedViewMapper() {
        return (rs, idx) -> new SavedDiscoveryView(
            UUID.fromString(rs.getString("id")),
            UUID.fromString(rs.getString("user_id")),
            rs.getString("name"),
            rs.getString("description"),
            parseMap(rs.getString("filter_state")),
            parseMap(rs.getString("viewport")),
            toInstant(rs.getTimestamp("created_at")),
            toInstant(rs.getTimestamp("updated_at"))
        );
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj != null ? obj : Map.of());
        } catch (Exception e) {
            return "{}";
        }
    }

    private List<String> parseList(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private Map<String, Object> parseMap(String raw) {
        if (raw == null || raw.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    private UUID toUuid(String s) {
        return s != null && !s.isBlank() ? UUID.fromString(s) : null;
    }

    private Instant toInstant(Timestamp ts) {
        return ts != null ? ts.toInstant() : null;
    }

    private Timestamp toTimestamp(Instant i) {
        return i != null ? Timestamp.from(i) : null;
    }

    private LocalDate toLocalDate(java.sql.Date d) {
        return d != null ? d.toLocalDate() : null;
    }

    private Double getNullableDouble(ResultSet rs, String col) throws SQLException {
        double v = rs.getDouble(col);
        return rs.wasNull() ? null : v;
    }

    private Integer getNullableInt(ResultSet rs, String col) throws SQLException {
        int v = rs.getInt(col);
        return rs.wasNull() ? null : v;
    }
}
