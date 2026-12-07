package com.echoarchive.discovery.domain.model;

import com.echoarchive.discovery.domain.model.DiscoveryEnums.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Temporal, historical timeline, cultural relationship, and saved discovery view models.
 */
public final class TimelineAndRelationshipModels {

    private TimelineAndRelationshipModels() {}

    /**
     * Normalized inclusive astronomical year interval where negative years denote BCE
     * (e.g., -300 = 300 BCE, 0 = 1 BCE in astronomical numbering or documented convention).
     * Null bounds represent open-ended BEFORE/AFTER intervals; both null when UNKNOWN.
     */
    public record TemporalRange(
        Integer startYear,
        Integer endYear,
        boolean openStart,
        boolean openEnd,
        boolean unknown
    ) {}

    public record HistoricalEvent(
        UUID id,
        String title,
        String description,
        DateType dateType,
        DatePrecision datePrecision,
        LocalDate startDate,
        LocalDate endDate,
        Integer startYear,
        Integer endYear,
        Integer approximateYear,
        Double sortYear,
        CalendarSystem calendarSystem,
        String displayDate,
        UUID historicalPeriodId,
        String historicalPeriodName,
        String uncertaintyExplanation,
        UUID createdBy,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record TemporalAssociation(
        UUID id,
        UUID archiveRecordId,
        UUID historicalEventId,
        DateType associationType,
        Map<String, Object> sourceReference,
        ReviewStatus verificationStatus,
        boolean inferred,
        UUID createdBy,
        UUID reviewedBy,
        Instant reviewedAt,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record TimelineEntry(
        UUID eventId,
        UUID archiveRecordId,
        String recordTitle,
        UUID organizationId,
        UUID collectionId,
        String categoryName,
        String languageCode,
        String title,
        String description,
        DateType dateType,
        DatePrecision datePrecision,
        LocalDate startDate,
        LocalDate endDate,
        Integer startYear,
        Integer endYear,
        Integer approximateYear,
        Double sortYear,
        CalendarSystem calendarSystem,
        String displayDate,
        UUID historicalPeriodId,
        String historicalPeriodName,
        String uncertaintyExplanation,
        ReviewStatus verificationStatus,
        boolean inferred,
        Map<String, Object> sourceReference,
        UUID primaryLocationId,
        String primaryLocationName,
        Double primaryLocationLon,
        Double primaryLocationLat,
        boolean locationRestricted
    ) {}

    public record HistoricalPeriodSummary(
        UUID historicalPeriodId,
        String name,
        String description,
        Integer startYear,
        Integer endYear,
        String datePrecision,
        String region,
        long authorizedRecordCount,
        long eventCount,
        long exactCount,
        long approximateOrUncertainCount
    ) {}

    public record CulturalRelationshipEvidence(
        UUID id,
        UUID relationshipId,
        UUID sourceRecordId,
        UUID knowledgeDocumentId,
        UUID knowledgeChunkId,
        Map<String, Object> sourceReference,
        Instant createdAt
    ) {}

    public record CulturalRelationship(
        UUID id,
        UUID sourceRecordId,
        String sourceRecordTitle,
        UUID targetRecordId,
        String targetRecordTitle,
        CulturalRelationshipType relationshipType,
        String description,
        ReviewStatus status,
        UUID createdBy,
        UUID reviewedBy,
        Instant reviewedAt,
        String reviewNotes,
        List<CulturalRelationshipEvidence> evidence,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record SavedDiscoveryView(
        UUID id,
        UUID userId,
        String name,
        String description,
        Map<String, Object> filterState,
        Map<String, Object> viewport,
        Instant createdAt,
        Instant updatedAt
    ) {}
}
