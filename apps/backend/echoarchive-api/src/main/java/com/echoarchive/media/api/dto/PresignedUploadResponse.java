package com.echoarchive.media.api.dto;

import java.net.URL;

/**
 * Response DTO for presigned upload URL
 */
public record PresignedUploadResponse(
    String method,
    URL url,
    long expirationSeconds,
    String objectKey
) {}
