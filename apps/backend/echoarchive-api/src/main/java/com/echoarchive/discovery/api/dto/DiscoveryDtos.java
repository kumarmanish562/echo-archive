package com.echoarchive.discovery.api.dto;

import com.echoarchive.discovery.domain.model.DiscoveryEnums.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class DiscoveryDtos {

    private DiscoveryDtos() {}

    public record CreateLocationRequest(
        @NotNull UUID organizationId,
        @NotBlank @Size(max = 250) String name,
        List<String> alternateNames,
        @Size(max = 2) String countryCode,
        String administrativeLevel1,
        String administrativeLevel2,
        String administrativeLevel3,
        String locality,
        String locationType,
        Double longitude,
        Double latitude,
        Double publicLongitude,
        Double publicLatitude,
        GeographicPrecision precision,
        Map<String, Object> sourceReference
    ) {}

    public record AssociateLocationRequest(
        @NotNull UUID locationId,
        UUID regionId,
        @NotNull GeographicAssociationType associationType,
        GeographicPrecision precision,
        String originalPlaceName,
        String description,
        Map<String, Object> sourceReference,
        boolean inferred
    ) {}

    public record UpdateDisclosurePolicyRequest(
        @NotNull UUID organizationId,
        UUID collectionId,
        @NotNull LocationVisibility visibility,
        GeneralizationLevel generalizationLevel,
        Integer minimumDisplayScale,
        String reasonCode,
        Instant expiresAt
    ) {}

    public record CreateTimelineEventRequest(
        @NotBlank @Size(max = 300) String title,
        String description,
        @NotNull DateType dateType,
        @NotNull DatePrecision datePrecision,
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
    ) {}

    public record ProposeRelationshipRequest(
        @NotNull UUID sourceRecordId,
        @NotNull UUID targetRecordId,
        @NotNull CulturalRelationshipType relationshipType,
        @Size(max = 2000) String description,
        @NotNull List<Map<String, Object>> supportingReferences
    ) {}

    public record ReviewRelationshipRequest(
        @NotNull ReviewStatus decision,
        @Size(max = 2000) String reviewNotes
    ) {}

    public record SaveViewRequest(
        @NotBlank @Size(max = 180) String name,
        @Size(max = 1000) String description,
        Map<String, Object> filterState,
        Map<String, Object> viewport
    ) {}
}
