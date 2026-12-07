package com.echoarchive.discovery.domain.service;

import com.echoarchive.discovery.config.DiscoveryProperties;
import com.echoarchive.discovery.domain.model.DiscoveryEnums.*;
import com.echoarchive.discovery.domain.model.GeographicModels.*;
import com.echoarchive.discovery.domain.port.*;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

/**
 * Geographic discovery, PostGIS viewport GeoJSON generation, privacy-safe marker clustering,
 * regional hierarchy exploration, and location governance workflows.
 */
@Service
public class GeographicDiscoveryService {

    private final DiscoveryRepository repository;
    private final DiscoveryAuthorizationPort authorizationPort;
    private final GeographicPrivacyService privacyService;
    private final CoordinateAndGeometryValidator validator;
    private final DiscoveryCachePort cache;
    private final DiscoveryProperties properties;
    private final MeterRegistry meterRegistry;

    public GeographicDiscoveryService(
        DiscoveryRepository repository,
        DiscoveryAuthorizationPort authorizationPort,
        GeographicPrivacyService privacyService,
        CoordinateAndGeometryValidator validator,
        DiscoveryCachePort cache,
        DiscoveryProperties properties,
        @Nullable MeterRegistry meterRegistry
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.privacyService = privacyService;
        this.validator = validator;
        this.cache = cache;
        this.properties = properties;
        this.meterRegistry = meterRegistry;
    }

    public GeoJsonFeatureCollection getMapFeatures(
        UUID userId,
        boolean platformAdmin,
        Double west,
        Double south,
        Double east,
        Double north,
        UUID regionId,
        List<UUID> categoryIds,
        List<String> languageCodes,
        List<UUID> historicalPeriodIds,
        List<UUID> allowedRecordIds,
        Integer maxFeatures
    ) {
        long started = System.currentTimeMillis();
        authorizationPort.assertUserActive(userId);
        BoundingBox bbox = validator.validateBoundingBox(
            west, south, east, north, properties.getMap().getMaxBoundingBoxSpanDeg()
        );
        int limit = Math.min(
            maxFeatures != null && maxFeatures > 0 ? maxFeatures : properties.getMap().getMaxFeatures(),
            properties.getMap().getMaxFeatures()
        );
        ViewerContext viewer = authorizationPort.buildViewerContext(userId, platformAdmin);
        String cacheKey = buildCacheKey("map", userId, platformAdmin, bbox, regionId, categoryIds, languageCodes, historicalPeriodIds, allowedRecordIds, limit);

        GeoJsonFeatureCollection result = cache.getOrCompute(cacheKey, () -> {
            List<AuthorizedMapRecord> records = repository.findAuthorizedMapRecords(
                viewer, bbox, regionId, categoryIds, languageCodes, historicalPeriodIds, allowedRecordIds, limit
            );
            List<GeoJsonFeature> features = new ArrayList<>();
            int hiddenCount = 0;
            for (AuthorizedMapRecord rec : records) {
                boolean hasExplicitCollection = rec.collectionId() != null && viewer.hasGovernanceFor(rec.organizationId());
                GeographicDisplayLocation display = privacyService.resolveForViewer(
                    rec.location(),
                    rec.effectivePolicy(),
                    viewer,
                    new GeographicPrivacyService.UUIDCollectionContext(rec.organizationId(), rec.collectionId(), hasExplicitCollection)
                );
                if (display == null || !display.visibleOnMap() || display.longitude() == null || display.latitude() == null) {
                    hiddenCount++;
                    continue;
                }
                Map<String, Object> props = new LinkedHashMap<>();
                props.put("recordId", rec.archiveRecordId());
                props.put("associationId", rec.associationId());
                props.put("locationId", display.locationId());
                props.put("title", rec.recordTitle());
                props.put("locationName", display.displayName());
                props.put("category", rec.categoryName());
                props.put("languageCode", rec.languageCode());
                props.put("historicalPeriod", rec.historicalPeriodName());
                props.put("associationType", rec.associationType().name());
                props.put("verificationStatus", rec.verificationStatus().name());
                props.put("locationPrecision", display.displayPrecision().name());
                props.put("visibility", display.effectiveVisibility().name());
                props.put("coordinatesGeneralized", display.coordinatesGeneralized());
                if (display.privacyNotice() != null) {
                    props.put("privacyNotice", display.privacyNotice());
                }
                features.add(GeoJsonFeature.point(display.longitude(), display.latitude(), props));
            }
            return GeoJsonFeatureCollection.of(features, Map.of(
                "totalAuthorizedRecords", records.size(),
                "renderedMarkers", features.size(),
                "redactedFromMapCount", hiddenCount,
                "limit", limit
            ));
        });

        long elapsed = System.currentTimeMillis() - started;
        recordMetric("echo.discovery.map.duration", elapsed, result.features().size());
        return result;
    }

    /**
     * Server-side spatial clustering computed strictly AFTER authorization and privacy transformations,
     * ensuring hidden/restricted sites never inflate cluster counts or leak proximity.
     */
    public GeoJsonFeatureCollection getMapClusters(
        UUID userId,
        boolean platformAdmin,
        Double west,
        Double south,
        Double east,
        Double north,
        UUID regionId,
        List<UUID> categoryIds,
        List<String> languageCodes,
        List<UUID> historicalPeriodIds,
        List<UUID> allowedRecordIds,
        Double gridDegrees
    ) {
        long started = System.currentTimeMillis();
        GeoJsonFeatureCollection raw = getMapFeatures(
            userId, platformAdmin, west, south, east, north,
            regionId, categoryIds, languageCodes, historicalPeriodIds, allowedRecordIds,
            properties.getMap().getMaxFeatures()
        );
        double grid = gridDegrees != null && gridDegrees > 0.05 && gridDegrees <= 20.0
            ? gridDegrees
            : properties.getMap().getClusterGridDegrees();

        Map<String, List<GeoJsonFeature>> buckets = new LinkedHashMap<>();
        for (GeoJsonFeature f : raw.features()) {
            @SuppressWarnings("unchecked")
            List<Double> coords = (List<Double>) f.geometry().coordinates();
            double lon = coords.get(0);
            double lat = coords.get(1);
            long gx = Math.round(Math.floor(lon / grid));
            long gy = Math.round(Math.floor(lat / grid));
            buckets.computeIfAbsent(gx + ":" + gy, k -> new ArrayList<>()).add(f);
        }

        List<GeoJsonFeature> clusters = new ArrayList<>();
        for (List<GeoJsonFeature> group : buckets.values()) {
            if (group.size() == 1) {
                clusters.add(group.get(0));
                continue;
            }
            double sumLon = 0.0;
            double sumLat = 0.0;
            Set<String> distinctRecords = new HashSet<>();
            for (GeoJsonFeature item : group) {
                @SuppressWarnings("unchecked")
                List<Double> c = (List<Double>) item.geometry().coordinates();
                sumLon += c.get(0);
                sumLat += c.get(1);
                distinctRecords.add(String.valueOf(item.properties().get("recordId")));
            }
            double avgLon = Math.round((sumLon / group.size()) * 10000.0) / 10000.0;
            double avgLat = Math.round((sumLat / group.size()) * 10000.0) / 10000.0;
            Map<String, Object> props = new LinkedHashMap<>();
            props.put("cluster", true);
            props.put("authorizedRecordCount", distinctRecords.size());
            props.put("markerCount", group.size());
            props.put("gridDegrees", grid);
            clusters.add(GeoJsonFeature.point(avgLon, avgLat, props));
        }
        long elapsed = System.currentTimeMillis() - started;
        recordMetric("echo.discovery.cluster.duration", elapsed, clusters.size());
        return GeoJsonFeatureCollection.of(clusters, Map.of(
            "clusterCount", clusters.size(),
            "gridDegrees", grid
        ));
    }

    public GeographicDisplayLocation getAuthorizedLocation(UUID userId, boolean platformAdmin, UUID locationId, UUID organizationId, UUID collectionId) {
        authorizationPort.assertUserActive(userId);
        GeographicLocation location = repository.findLocationById(locationId)
            .orElseThrow(() -> new DiscoveryNotFoundException("Location not found: " + locationId));
        GeographicDisclosurePolicy policy = repository.resolveEffectivePolicy(locationId, collectionId, organizationId).orElse(null);
        ViewerContext viewer = authorizationPort.buildViewerContext(userId, platformAdmin);
        boolean hasExplicitCollection = collectionId != null && authorizationPort.canGovernLocation(userId, organizationId, collectionId, platformAdmin);
        return privacyService.resolveForViewer(
            location,
            policy,
            viewer,
            new GeographicPrivacyService.UUIDCollectionContext(organizationId, collectionId, hasExplicitCollection)
        );
    }

    public List<GeographicRegion> browseRegions(UUID userId, RegionType regionType, UUID parentRegionId, String countryCode, String query, int limit) {
        authorizationPort.assertUserActive(userId);
        int bounded = Math.min(Math.max(limit, 1), 200);
        return repository.findRegions(regionType, parentRegionId, countryCode, validator.normalizePlaceName(query), bounded);
    }

    public RegionSummary getRegionDetails(UUID userId, boolean platformAdmin, UUID regionId) {
        authorizationPort.assertUserActive(userId);
        ViewerContext viewer = authorizationPort.buildViewerContext(userId, platformAdmin);
        RegionSummary summary = repository.computeRegionSummary(viewer, regionId);
        if (summary == null) {
            throw new DiscoveryNotFoundException("Region not found: " + regionId);
        }
        return summary;
    }

    public List<GeographicNameVariant> searchPlaceSuggestions(UUID userId, String query, int limit) {
        authorizationPort.assertUserActive(userId);
        if (query == null || query.isBlank()) {
            return List.of();
        }
        int bounded = Math.min(Math.max(limit, 1), 50);
        return repository.searchPlaceSuggestions(validator.normalizePlaceName(query), bounded);
    }

    @Transactional
    public GeographicLocation createLocation(
        UUID userId,
        boolean platformAdmin,
        UUID organizationId,
        String name,
        List<String> alternateNames,
        String countryCode,
        String admin1,
        String admin2,
        String admin3,
        String locality,
        String locationType,
        Double longitude,
        Double latitude,
        Double publicLongitude,
        Double publicLatitude,
        GeographicPrecision precision,
        Map<String, Object> sourceReference
    ) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "discovery.location.manage", platformAdmin);
        validator.validateCoordinates(longitude, latitude);
        validator.validateCoordinates(publicLongitude, publicLatitude);
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Location name is required");
        }
        Instant now = Instant.now();
        GeographicLocation loc = new GeographicLocation(
            UUID.randomUUID(),
            name.trim(),
            validator.normalizePlaceName(name),
            alternateNames != null ? alternateNames : List.of(),
            countryCode != null ? countryCode.trim().toUpperCase(Locale.ROOT) : null,
            admin1,
            admin2,
            admin3,
            locality,
            locationType != null ? locationType : "LOCALITY",
            latitude,
            longitude,
            validator.toPointWkt(longitude, latitude),
            publicLatitude,
            publicLongitude,
            validator.toPointWkt(publicLongitude, publicLatitude),
            precision != null ? precision : GeographicPrecision.UNKNOWN,
            sourceReference != null ? sourceReference : Map.of(),
            userId,
            now,
            now
        );
        GeographicLocation saved = repository.saveLocation(loc);
        // Default policy upon creation is strictly conservative (RESTRICTED) until reviewed.
        GeographicDisclosurePolicy defaultPolicy = new GeographicDisclosurePolicy(
            UUID.randomUUID(),
            saved.id(),
            null,
            organizationId,
            LocationVisibility.RESTRICTED,
            GeneralizationLevel.DISTRICT,
            null,
            "INITIAL_CONSERVATIVE_DEFAULT",
            null,
            null,
            null,
            1,
            now,
            now
        );
        repository.saveDisclosurePolicy(defaultPolicy);
        repository.recordAuditLog(organizationId, userId, "GEOGRAPHIC_LOCATION_CREATED", "GEOGRAPHIC_LOCATION", saved.id(), "{}");
        return saved;
    }

    @Transactional
    public GeographicAssociation associateArchiveLocation(
        UUID userId,
        boolean platformAdmin,
        UUID archiveRecordId,
        UUID locationId,
        UUID regionId,
        GeographicAssociationType associationType,
        GeographicPrecision precision,
        String originalPlaceName,
        String description,
        Map<String, Object> sourceReference,
        boolean inferred
    ) {
        authorizationPort.assertRecordPermission(userId, archiveRecordId, "discovery.location.manage", platformAdmin);
        repository.findLocationById(locationId)
            .orElseThrow(() -> new DiscoveryNotFoundException("Location not found: " + locationId));
        if (associationType == null) {
            throw new IllegalArgumentException("associationType is required");
        }
        Instant now = Instant.now();
        GeographicAssociation assoc = new GeographicAssociation(
            UUID.randomUUID(),
            archiveRecordId,
            locationId,
            regionId,
            associationType,
            precision != null ? precision : GeographicPrecision.UNKNOWN,
            originalPlaceName,
            description,
            sourceReference != null ? sourceReference : Map.of(),
            ReviewStatus.UNREVIEWED,
            inferred,
            userId,
            null,
            null,
            1,
            now,
            now
        );
        GeographicAssociation saved = repository.saveGeographicAssociation(assoc);
        cache.invalidateForLocation(locationId);
        repository.recordAuditLog(null, userId, "ARCHIVE_GEOGRAPHIC_ASSOCIATION_CREATED", "ARCHIVE_GEOGRAPHIC_ASSOCIATION", saved.id(), "{}");
        return saved;
    }

    @Transactional
    public GeographicDisclosurePolicy updateDisclosurePolicy(
        UUID userId,
        boolean platformAdmin,
        UUID organizationId,
        UUID locationId,
        UUID collectionId,
        LocationVisibility visibility,
        GeneralizationLevel generalizationLevel,
        Integer minimumDisplayScale,
        String reasonCode,
        Instant expiresAt
    ) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "discovery.policy.manage", platformAdmin);
        repository.findLocationById(locationId)
            .orElseThrow(() -> new DiscoveryNotFoundException("Location not found: " + locationId));
        Instant now = Instant.now();
        GeographicDisclosurePolicy policy = new GeographicDisclosurePolicy(
            UUID.randomUUID(),
            locationId,
            collectionId,
            organizationId,
            visibility != null ? visibility : LocationVisibility.RESTRICTED,
            generalizationLevel != null ? generalizationLevel : GeneralizationLevel.DISTRICT,
            minimumDisplayScale,
            reasonCode,
            userId,
            now,
            expiresAt,
            1,
            now,
            now
        );
        GeographicDisclosurePolicy saved = repository.saveDisclosurePolicy(policy);
        cache.invalidateForLocation(locationId);
        repository.recordAuditLog(organizationId, userId, "GEOGRAPHIC_DISCLOSURE_POLICY_UPDATED", "GEOGRAPHIC_LOCATION", locationId,
            "{\"visibility\":\"" + saved.visibility().name() + "\"}");
        return saved;
    }

    private String buildCacheKey(Object... parts) {
        return "geo:" + Arrays.deepHashCode(parts);
    }

    private void recordMetric(String name, long durationMs, int count) {
        if (meterRegistry != null) {
            meterRegistry.timer(name).record(durationMs, java.util.concurrent.TimeUnit.MILLISECONDS);
            meterRegistry.summary(name + ".features").record(count);
        }
    }
}
