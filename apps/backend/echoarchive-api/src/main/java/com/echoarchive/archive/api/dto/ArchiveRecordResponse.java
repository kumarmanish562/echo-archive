package com.echoarchive.archive.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for archive record response
 */
public record ArchiveRecordResponse(
    UUID id,
    UUID organizationId,
    UUID collectionId,
    String collectionName,
    String title,
    String slug,
    String description,
    UUID categoryId,
    String categoryCode,
    String categoryName,
    UUID primaryLanguageId,
    String languageCode,
    String languageName,
    UUID historicalPeriodId,
    String region,
    String creator,
    String contributorName,
    String visibility,
    String status,
    int version,
    Instant createdAt,
    Instant updatedAt
) {
}