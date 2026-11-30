package com.echoarchive.media.api.dto;

import java.util.UUID;

/**
 * Request DTO for creating media upload
 */
public record CreateUploadRequest(
    UUID organizationId,
    UUID archiveRecordId,
    String originalFilename,
    String contentType,
    long fileSizeBytes,
    String visibility
) {}
