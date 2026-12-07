package com.echoarchive.discovery.domain.model;

import com.echoarchive.discovery.domain.model.DiscoveryEnums.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Geospatial domain entities, viewer-transformed DTOs, regions, and GeoJSON structures.
 */
public final class GeographicModels {

    private GeographicModels() {}

    public record BoundingBox(double west, double south, double east, double north) {
        public boolean crossesAntimeridian() {
            return west > east;
        }
    }

    public record ViewerContext(
        UUID userId,
        boolean platformAdmin,
        List<UUID> activeOrganizationIds,
        List<UUID> governanceOrganizationIds
    ) {
        public boolean isMemberOf(UUID orgId) {
            return orgId != null && activeOrganizationIds != null && activeOrganizationIds.contains(orgId);
        }

        public boolean hasGovernanceFor(UUID orgId) {
            return platformAdmin || (orgId != null && governanceOrganizationIds != null && governanceOrganizationIds.contains(orgId));
        }
    }

    public record GeographicLocation(
        UUID id,
        String name,
        String normalizedName,
        List<String> alternateNames,
        String countryCode,
        String administrativeLevel1,
        String administrativeLevel2,
        String administrativeLevel3,
        String locality,
        String locationType,
        Double latitude,
        Double longitude,
        String geometryWkt,
        Double publicLatitude,
        Double publicLongitude,
        String publicGeometryWkt,
        GeographicPrecision precision,
        Map<String, Object> sourceReference,
        UUID createdBy,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record GeographicDisclosurePolicy(
        UUID id,
        UUID locationId,
        UUID collectionId,
        UUID organizationId,
        LocationVisibility visibility,
        GeneralizationLevel generalizationLevel,
        Integer minimumDisplayScale,
        String reasonCode,
        UUID approvedBy,
        Instant approvedAt,
        Instant expiresAt,
        int policyVersion,
        Instant createdAt,
        Instant updatedAt
    ) {
        public boolean isApprovedAndActive(Instant now) {
            return approvedAt != null && (expiresAt == null || expiresAt.isAfter(now));
        }
    }

    /**
     * Privacy-transformed representation safe to send to a specific viewer.
     * Exact coordinates are omitted whenever visibility or approval rules restrict disclosure.
     */
    public record GeographicDisplayLocation(
        UUID locationId,
        String displayName,
        List<String> alternateNames,
        String countryCode,
        String administrativeLevel1,
        String administrativeLevel2,
        String locality,
        LocationVisibility effectiveVisibility,
        GeographicPrecision displayPrecision,
        boolean visibleOnMap,
        boolean coordinatesGeneralized,
        boolean restrictedRedacted,
        Double longitude,
        Double latitude,
        String geoJsonGeometryType,
        Object geoJsonCoordinates,
        String privacyNotice
    ) {}

    public record GeographicRegion(
        UUID id,
        String name,
        String normalizedName,
        String regionCode,
        RegionType regionType,
        UUID parentRegionId,
        String countryCode,
        Double centroidLat,
        Double centroidLon,
        String boundaryGeometryWkt,
        Integer validFromYear,
        Integer validToYear,
        boolean historical,
        String description,
        Map<String, Object> sourceReference,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record GeographicNameVariant(
        UUID id,
        UUID locationId,
        UUID regionId,
        String name,
        String normalizedName,
        String languageCode,
        String scriptCode,
        NameVariantType nameType,
        Integer validFromYear,
        Integer validToYear,
        Map<String, Object> sourceReference
    ) {}

    public record GeographicAssociation(
        UUID id,
        UUID archiveRecordId,
        UUID locationId,
        UUID regionId,
        GeographicAssociationType associationType,
        GeographicPrecision precision,
        String originalPlaceName,
        String description,
        Map<String, Object> sourceReference,
        ReviewStatus verificationStatus,
        boolean inferred,
        UUID createdBy,
        UUID reviewedBy,
        Instant reviewedAt,
        int versionNumber,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record AuthorizedMapRecord(
        UUID associationId,
        UUID archiveRecordId,
        String recordTitle,
        UUID organizationId,
        UUID collectionId,
        UUID categoryId,
        String categoryName,
        String languageCode,
        UUID historicalPeriodId,
        String historicalPeriodName,
        GeographicAssociationType associationType,
        ReviewStatus verificationStatus,
        String originalPlaceName,
        GeographicLocation location,
        GeographicDisclosurePolicy effectivePolicy
    ) {}

    public record GeoJsonGeometry(
        String type,
        Object coordinates
    ) {}

    public record GeoJsonFeature(
        String type,
        GeoJsonGeometry geometry,
        Map<String, Object> properties
    ) {
        public static GeoJsonFeature point(double lon, double lat, Map<String, Object> properties) {
            return new GeoJsonFeature("Feature", new GeoJsonGeometry("Point", List.of(lon, lat)), properties);
        }
    }

    public record GeoJsonFeatureCollection(
        String type,
        List<GeoJsonFeature> features,
        Map<String, Object> metadata
    ) {
        public static GeoJsonFeatureCollection of(List<GeoJsonFeature> features, Map<String, Object> metadata) {
            return new GeoJsonFeatureCollection("FeatureCollection", features, metadata);
        }
    }

    public record RegionSummary(
        UUID regionId,
        String name,
        RegionType administrativeLevel,
        UUID parentRegionId,
        String parentRegionName,
        String countryCode,
        boolean historical,
        Integer validFromYear,
        Integer validToYear,
        long authorizedRecordCount,
        long authorizedCollectionCount,
        List<String> availableCategories,
        List<String> languages,
        List<String> historicalPeriods,
        Double centroidLon,
        Double centroidLat
    ) {}
}
