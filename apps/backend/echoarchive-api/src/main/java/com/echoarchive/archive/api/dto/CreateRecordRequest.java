package com.echoarchive.archive.api.dto;

import java.util.UUID;

/**
 * DTO for creating archive record
 */
public record CreateRecordRequest(
    UUID collectionId,
    String title,
    String slug,
    String description,
    UUID categoryId,
    UUID primaryLanguageId,
    UUID historicalPeriodId,
    String region,
    String creator,
    String visibility
) {
}