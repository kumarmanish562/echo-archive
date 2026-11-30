package com.echoarchive.collection.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for collection response
 */
public record CollectionResponse(
    UUID id,
    UUID organizationId,
    String name,
    String slug,
    String description,
    UUID coverAssetId,
    String visibility,
    String status,
    UUID createdById,
    UUID updatedById,
    Instant createdAt,
    Instant updatedAt
) {
}