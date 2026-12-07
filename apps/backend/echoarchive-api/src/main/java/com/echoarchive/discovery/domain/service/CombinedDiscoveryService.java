package com.echoarchive.discovery.domain.service;

import com.echoarchive.discovery.domain.model.DiscoveryEnums.*;
import com.echoarchive.discovery.domain.model.GeographicModels.GeoJsonFeatureCollection;
import com.echoarchive.discovery.domain.model.TimelineAndRelationshipModels.SavedDiscoveryView;
import com.echoarchive.discovery.domain.model.TimelineAndRelationshipModels.TimelineEntry;
import com.echoarchive.discovery.domain.port.DiscoveryAuthorizationPort;
import com.echoarchive.discovery.domain.port.DiscoveryRepository;
import com.echoarchive.search.domain.model.GroupedSearchResult;
import com.echoarchive.search.domain.model.SearchMode;
import com.echoarchive.search.domain.model.SearchQuery;
import com.echoarchive.search.domain.service.HybridSearchService;
import org.springframework.lang.Nullable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

/**
 * Synchronized combined Map + Timeline + Search exploration and Saved Discovery Views.
 * Re-validates live permissions whenever saved discovery views are opened.
 */
@Service
public class CombinedDiscoveryService {

    private final GeographicDiscoveryService geographicService;
    private final TimelineDiscoveryService timelineService;
    private final DiscoveryRepository repository;
    private final DiscoveryAuthorizationPort authorizationPort;
    private final HybridSearchService hybridSearchService;

    public CombinedDiscoveryService(
        GeographicDiscoveryService geographicService,
        TimelineDiscoveryService timelineService,
        DiscoveryRepository repository,
        DiscoveryAuthorizationPort authorizationPort,
        @Nullable HybridSearchService hybridSearchService
    ) {
        this.geographicService = geographicService;
        this.timelineService = timelineService;
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.hybridSearchService = hybridSearchService;
    }

    public CombinedDiscoveryResult explore(
        UUID userId,
        boolean platformAdmin,
        String searchQueryText,
        Double west,
        Double south,
        Double east,
        Double north,
        UUID regionId,
        List<UUID> categoryIds,
        List<String> languageCodes,
        List<UUID> historicalPeriodIds,
        Integer fromYear,
        Integer toYear,
        List<DateType> dateTypes,
        List<DatePrecision> datePrecisions,
        boolean cluster,
        int timelinePage,
        int timelineSize
    ) {
        authorizationPort.assertUserActive(userId);
        List<UUID> allowedRecordIds = resolveSearchRecordScope(userId, platformAdmin, searchQueryText, categoryIds, languageCodes, historicalPeriodIds);

        GeoJsonFeatureCollection mapFeatures = cluster
            ? geographicService.getMapClusters(
                userId, platformAdmin, west, south, east, north,
                regionId, categoryIds, languageCodes, historicalPeriodIds, allowedRecordIds, null
            )
            : geographicService.getMapFeatures(
                userId, platformAdmin, west, south, east, north,
                regionId, categoryIds, languageCodes, historicalPeriodIds, allowedRecordIds, null
            );

        List<TimelineEntry> timelineEntries = timelineService.queryTimeline(
            userId, platformAdmin, fromYear, toYear, dateTypes, datePrecisions,
            regionId, categoryIds, languageCodes, historicalPeriodIds, null, allowedRecordIds,
            timelinePage, timelineSize
        );

        return new CombinedDiscoveryResult(mapFeatures, timelineEntries, allowedRecordIds != null ? allowedRecordIds.size() : null);
    }

    @Transactional
    public SavedDiscoveryView createSavedView(UUID userId, String name, String description, Map<String, Object> filterState, Map<String, Object> viewport) {
        authorizationPort.assertUserActive(userId);
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Saved view name is required");
        }
        Instant now = Instant.now();
        SavedDiscoveryView view = new SavedDiscoveryView(
            UUID.randomUUID(),
            userId,
            name.trim(),
            description,
            filterState != null ? filterState : Map.of(),
            viewport != null ? viewport : Map.of(),
            now,
            now
        );
        return repository.saveSavedView(view);
    }

    public List<SavedDiscoveryView> listSavedViews(UUID userId) {
        authorizationPort.assertUserActive(userId);
        return repository.findSavedViewsByUser(userId);
    }

    @Transactional
    public SavedDiscoveryView updateSavedView(UUID userId, UUID viewId, String name, String description, Map<String, Object> filterState, Map<String, Object> viewport) {
        authorizationPort.assertUserActive(userId);
        SavedDiscoveryView existing = repository.findSavedViewById(viewId)
            .orElseThrow(() -> new DiscoveryNotFoundException("Saved discovery view not found: " + viewId));
        if (!existing.userId().equals(userId)) {
            throw new AccessDeniedException("Cannot update another user's saved view");
        }
        SavedDiscoveryView updated = new SavedDiscoveryView(
            existing.id(),
            existing.userId(),
            name != null && !name.isBlank() ? name.trim() : existing.name(),
            description != null ? description : existing.description(),
            filterState != null ? filterState : existing.filterState(),
            viewport != null ? viewport : existing.viewport(),
            existing.createdAt(),
            Instant.now()
        );
        return repository.saveSavedView(updated);
    }

    @Transactional
    public void deleteSavedView(UUID userId, UUID viewId) {
        authorizationPort.assertUserActive(userId);
        SavedDiscoveryView existing = repository.findSavedViewById(viewId)
            .orElseThrow(() -> new DiscoveryNotFoundException("Saved discovery view not found: " + viewId));
        if (!existing.userId().equals(userId)) {
            throw new AccessDeniedException("Cannot delete another user's saved view");
        }
        repository.deleteSavedView(viewId, userId);
    }

    private List<UUID> resolveSearchRecordScope(
        UUID userId,
        boolean platformAdmin,
        String searchQueryText,
        List<UUID> categoryIds,
        List<String> languageCodes,
        List<UUID> historicalPeriodIds
    ) {
        if (searchQueryText == null || searchQueryText.isBlank() || hybridSearchService == null) {
            return null;
        }
        SearchQuery q = new SearchQuery(
            searchQueryText.trim(),
            SearchMode.HYBRID,
            languageCodes != null ? languageCodes : List.of(),
            categoryIds != null ? categoryIds : List.of(),
            List.of(),
            List.of(),
            null,
            false,
            true,
            0,
            100
        );
        var page = hybridSearchService.search(q, userId, platformAdmin);
        List<UUID> ids = new ArrayList<>();
        if (page != null && page.results() != null) {
            for (GroupedSearchResult grp : page.results()) {
                if (grp.archiveRecordId() != null) {
                    ids.add(grp.archiveRecordId());
                }
            }
        }
        return ids;
    }

    public record CombinedDiscoveryResult(
        GeoJsonFeatureCollection map,
        List<TimelineEntry> timeline,
        Integer searchMatchedRecordCount
    ) {}
}
