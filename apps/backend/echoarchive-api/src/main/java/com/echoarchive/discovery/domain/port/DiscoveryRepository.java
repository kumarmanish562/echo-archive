package com.echoarchive.discovery.domain.port;

import com.echoarchive.discovery.domain.model.DiscoveryEnums.*;
import com.echoarchive.discovery.domain.model.GeographicModels.*;
import com.echoarchive.discovery.domain.model.TimelineAndRelationshipModels.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence boundary for PostGIS spatial locations, regions, historical timelines,
 * cultural relationships, and saved discovery views.
 */
public interface DiscoveryRepository {

    GeographicLocation saveLocation(GeographicLocation location);

    Optional<GeographicLocation> findLocationById(UUID id);

    GeographicDisclosurePolicy saveDisclosurePolicy(GeographicDisclosurePolicy policy);

    Optional<GeographicDisclosurePolicy> resolveEffectivePolicy(UUID locationId, UUID collectionId, UUID organizationId);

    GeographicAssociation saveGeographicAssociation(GeographicAssociation association);

    List<GeographicAssociation> findGeographicAssociationsByRecord(UUID archiveRecordId);

    List<AuthorizedMapRecord> findAuthorizedMapRecords(
        ViewerContext viewer,
        BoundingBox bbox,
        UUID regionId,
        List<UUID> categoryIds,
        List<String> languageCodes,
        List<UUID> historicalPeriodIds,
        List<UUID> allowedRecordIds,
        int limit
    );

    GeographicRegion saveRegion(GeographicRegion region);

    Optional<GeographicRegion> findRegionById(UUID regionId);

    List<GeographicRegion> findRegions(RegionType regionType, UUID parentRegionId, String countryCode, String query, int limit);

    GeographicNameVariant saveNameVariant(GeographicNameVariant variant);

    List<GeographicNameVariant> searchPlaceSuggestions(String query, int limit);

    RegionSummary computeRegionSummary(ViewerContext viewer, UUID regionId);

    HistoricalEvent saveHistoricalEvent(HistoricalEvent event);

    Optional<HistoricalEvent> findHistoricalEventById(UUID eventId);

    TemporalAssociation saveTemporalAssociation(TemporalAssociation association);

    List<TimelineEntry> findAuthorizedTimelineEntries(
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
    );

    List<HistoricalPeriodSummary> summarizeHistoricalPeriods(ViewerContext viewer);

    CulturalRelationship saveRelationship(CulturalRelationship relationship);

    Optional<CulturalRelationship> findRelationshipById(UUID relationshipId);

    List<CulturalRelationship> findAuthorizedRelationshipsForRecord(ViewerContext viewer, UUID recordId);

    SavedDiscoveryView saveSavedView(SavedDiscoveryView view);

    Optional<SavedDiscoveryView> findSavedViewById(UUID viewId);

    List<SavedDiscoveryView> findSavedViewsByUser(UUID userId);

    void deleteSavedView(UUID viewId, UUID userId);

    void recordUsageEvent(UUID userId, String eventType, UUID regionId, UUID periodId, long durationMs, int resultCount);

    void recordAuditLog(UUID organizationId, UUID actorId, String action, String targetType, UUID targetId, String metadataJson);
}
