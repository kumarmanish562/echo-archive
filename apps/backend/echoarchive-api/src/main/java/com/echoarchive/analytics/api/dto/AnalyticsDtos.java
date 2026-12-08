package com.echoarchive.analytics.api.dto;

import com.echoarchive.analytics.domain.model.AnalyticsEnums.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

public final class AnalyticsDtos {

    private AnalyticsDtos() {}

    public record CreateReportRequest(
        AnalyticsScope scope,
        UUID organizationId,
        @NotNull ReportTemplate template,
        @NotNull ReportFormat format,
        LocalDate from,
        LocalDate to,
        UUID collectionId,
        UUID categoryId,
        String languageCode,
        UUID regionId,
        UUID historicalPeriodId,
        String timezone
    ) {}

    public record IngestAnalyticsEventRequest(
        @NotBlank String eventId,
        @NotNull AnalyticsEventType eventType,
        UUID organizationId,
        UUID archiveRecordId,
        String sessionId,
        String source,
        Instant occurredAt,
        Map<String, Object> metadata
    ) {}

    public record TriggerAggregationRequest(
        PeriodType periodType,
        LocalDate periodStart,
        LocalDate periodEnd
    ) {}
}
