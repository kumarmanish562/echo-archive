package com.echoarchive.discovery.domain.service;

import com.echoarchive.discovery.config.DiscoveryProperties;
import com.echoarchive.discovery.domain.model.DiscoveryEnums.*;
import com.echoarchive.discovery.domain.model.GeographicModels.GeographicDisplayLocation;
import com.echoarchive.discovery.domain.model.GeographicModels.GeographicLocation;
import com.echoarchive.discovery.domain.model.GeographicModels.ViewerContext;
import com.echoarchive.discovery.domain.model.TimelineAndRelationshipModels.*;
import com.echoarchive.discovery.domain.port.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

/**
 * Historical timeline exploration, multi-type date queries, period coverage statistics,
 * and temporal association workflows with location privacy preservation.
 */
@Service
public class TimelineDiscoveryService {

    private final DiscoveryRepository repository;
    private final DiscoveryAuthorizationPort authorizationPort;
    private final HistoricalDateService dateService;
    private final GeographicPrivacyService privacyService;
    private final DiscoveryCachePort cache;
    private final DiscoveryProperties properties;

    public TimelineDiscoveryService(
        DiscoveryRepository repository,
        DiscoveryAuthorizationPort authorizationPort,
        HistoricalDateService dateService,
        GeographicPrivacyService privacyService,
        DiscoveryCachePort cache,
        DiscoveryProperties properties
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.dateService = dateService;
        this.privacyService = privacyService;
        this.cache = cache;
        this.properties = properties;
    }

    public List<TimelineEntry> queryTimeline(
        UUID userId,
        boolean platformAdmin,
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
        int page,
        int size
    ) {
        authorizationPort.assertUserActive(userId);
        if (fromYear != null && toYear != null && fromYear > toYear) {
            throw new IllegalArgumentException("fromYear cannot be greater than toYear");
        }
        int boundedSize = Math.min(
            size > 0 ? size : properties.getTimeline().getDefaultPageSize(),
            properties.getTimeline().getMaxPageSize()
        );
        int boundedPage = Math.max(page, 0);
        int offset = boundedPage * boundedSize;

        ViewerContext viewer = authorizationPort.buildViewerContext(userId, platformAdmin);
        List<TimelineEntry> candidates = repository.findAuthorizedTimelineEntries(
            viewer, fromYear, toYear, dateTypes, datePrecisions, regionId,
            categoryIds, languageCodes, historicalPeriodIds, archiveRecordId, allowedRecordIds,
            offset, boundedSize
        );

        List<TimelineEntry> filtered = new ArrayList<>();
        for (TimelineEntry entry : candidates) {
            if (!dateService.intersects(
                entry.datePrecision(),
                entry.startYear(),
                entry.endYear(),
                entry.approximateYear(),
                fromYear,
                toYear
            )) {
                continue;
            }
            filtered.add(sanitizeLocationOnTimelineEntry(entry, viewer));
        }
        return filtered;
    }

    public HistoricalEvent getEventDetails(UUID userId, boolean platformAdmin, UUID eventId) {
        authorizationPort.assertUserActive(userId);
        return repository.findHistoricalEventById(eventId)
            .orElseThrow(() -> new DiscoveryNotFoundException("Historical event not found: " + eventId));
    }

    public List<HistoricalPeriodSummary> listHistoricalPeriods(UUID userId, boolean platformAdmin) {
        authorizationPort.assertUserActive(userId);
        ViewerContext viewer = authorizationPort.buildViewerContext(userId, platformAdmin);
        return cache.getOrCompute("periods:" + userId + ":" + platformAdmin,
            () -> repository.summarizeHistoricalPeriods(viewer));
    }

    @Transactional
    public HistoricalEvent createEventAndAssociateRecord(
        UUID userId,
        boolean platformAdmin,
        UUID archiveRecordId,
        String title,
        String description,
        DateType dateType,
        DatePrecision datePrecision,
        LocalDate startDate,
        LocalDate endDate,
        Integer startYear,
        Integer endYear,
        Integer approximateYear,
        CalendarSystem calendarSystem,
        String displayDate,
        UUID historicalPeriodId,
        String uncertaintyExplanation,
        Map<String, Object> sourceReference,
        boolean inferred
    ) {
        authorizationPort.assertRecordPermission(userId, archiveRecordId, "discovery.temporal.manage", platformAdmin);
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Event title is required");
        }
        HistoricalDateService.NormalizedTemporal norm = dateService.normalize(
            dateType, datePrecision, startDate, endDate, startYear, endYear, approximateYear, calendarSystem, displayDate
        );
        Instant now = Instant.now();
        HistoricalEvent event = new HistoricalEvent(
            UUID.randomUUID(),
            title.trim(),
            description,
            dateType,
            norm.precision(),
            startDate,
            endDate,
            norm.startYear(),
            norm.endYear(),
            norm.approximateYear(),
            norm.sortYear(),
            norm.calendarSystem(),
            norm.displayDate(),
            historicalPeriodId,
            null,
            uncertaintyExplanation,
            userId,
            now,
            now
        );
        HistoricalEvent savedEvent = repository.saveHistoricalEvent(event);
        TemporalAssociation assoc = new TemporalAssociation(
            UUID.randomUUID(),
            archiveRecordId,
            savedEvent.id(),
            dateType,
            sourceReference != null ? sourceReference : Map.of(),
            ReviewStatus.UNREVIEWED,
            inferred,
            userId,
            null,
            null,
            now,
            now
        );
        repository.saveTemporalAssociation(assoc);
        cache.invalidateByPrefix("periods:");
        repository.recordAuditLog(null, userId, "HISTORICAL_EVENT_ASSOCIATED", "ARCHIVE_RECORD", archiveRecordId, "{}");
        return savedEvent;
    }

    private TimelineEntry sanitizeLocationOnTimelineEntry(TimelineEntry entry, ViewerContext viewer) {
        if (entry.primaryLocationId() == null) {
            return entry;
        }
        GeographicLocation loc = repository.findLocationById(entry.primaryLocationId()).orElse(null);
        if (loc == null) {
            return entry;
        }
        var policy = repository.resolveEffectivePolicy(loc.id(), entry.collectionId(), entry.organizationId()).orElse(null);
        boolean hasGovernance = viewer.hasGovernanceFor(entry.organizationId());
        GeographicDisplayLocation display = privacyService.resolveForViewer(
            loc,
            policy,
            viewer,
            new GeographicPrivacyService.UUIDCollectionContext(entry.organizationId(), entry.collectionId(), hasGovernance)
        );
        boolean restricted = display == null || display.restrictedRedacted() || !display.visibleOnMap();
        return new TimelineEntry(
            entry.eventId(),
            entry.archiveRecordId(),
            entry.recordTitle(),
            entry.organizationId(),
            entry.collectionId(),
            entry.categoryName(),
            entry.languageCode(),
            entry.title(),
            entry.description(),
            entry.dateType(),
            entry.datePrecision(),
            entry.startDate(),
            entry.endDate(),
            entry.startYear(),
            entry.endYear(),
            entry.approximateYear(),
            entry.sortYear(),
            entry.calendarSystem(),
            entry.displayDate(),
            entry.historicalPeriodId(),
            entry.historicalPeriodName(),
            entry.uncertaintyExplanation(),
            entry.verificationStatus(),
            entry.inferred(),
            entry.sourceReference(),
            entry.primaryLocationId(),
            display != null ? display.displayName() : entry.primaryLocationName(),
            display != null && display.visibleOnMap() ? display.longitude() : null,
            display != null && display.visibleOnMap() ? display.latitude() : null,
            restricted
        );
    }
}
