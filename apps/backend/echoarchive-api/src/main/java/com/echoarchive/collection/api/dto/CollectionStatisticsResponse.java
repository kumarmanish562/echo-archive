package com.echoarchive.collection.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for collection statistics
 */
public record CollectionStatisticsResponse(
    UUID collectionId,
    int totalRecords,
    int publishedRecords,
    int draftRecords,
    int lastRecordCreatedAt,
    Instant lastRecordCreatedAtInstant
) {
}