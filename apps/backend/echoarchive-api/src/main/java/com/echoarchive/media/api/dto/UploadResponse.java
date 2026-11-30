package com.echoarchive.media.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for media upload
 */
public record UploadResponse(
    UUID id,
    UUID organizationId,
    UUID archiveRecordId,
    String originalFilename,
    String objectKey,
    String bucketName,
    String contentType,
    long fileSizeBytes,
    String status,
    String visibility,
    Instant createdAt
) {}
