package com.echoarchive.taxonomy.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for historical period
 */
public record HistoricalPeriodResponse(
    UUID id,
    String name,
    String description,
    Integer startYear,
    Integer endYear,
    String datePrecision,
    String region,
    Instant createdAt
) {
}