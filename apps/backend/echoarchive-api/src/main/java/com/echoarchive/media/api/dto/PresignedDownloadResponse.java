package com.echoarchive.media.api.dto;

import java.net.URL;

/**
 * Response DTO for presigned download URL
 */
public record PresignedDownloadResponse(
    String method,
    URL url,
    long expirationSeconds,
    String objectKey
) {}
