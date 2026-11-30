package com.echoarchive.language.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for dialect
 */
public record DialectResponse(
    UUID id,
    UUID languageId,
    String name,
    String region,
    String description,
    String communityName,
    boolean active,
    Instant createdAt
) {}
