package com.echoarchive.media.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for media asset
 */
public record MediaResponse(
    UUID id,
    UUID organizationId,
    UUID archiveRecordId,
    UUID uploadedById,
    String originalFilename,
    String objectKey,
    String bucketName,
    String mediaType,
    String contentType,
    String fileExtension,
    long fileSizeBytes,
    String checksumSha256,
    String status,
    String visibility,
    Instant createdAt,
    Instant verifiedAt,
    Instant updatedAt
) {}
