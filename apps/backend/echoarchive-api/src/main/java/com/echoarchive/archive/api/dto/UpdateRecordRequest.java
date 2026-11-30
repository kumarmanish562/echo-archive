package com.echoarchive.archive.api.dto;

import java.util.UUID;

/**
 * DTO for updating archive record
 */
public record UpdateRecordRequest(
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