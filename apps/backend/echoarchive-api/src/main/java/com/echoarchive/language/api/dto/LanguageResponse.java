package com.echoarchive.language.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for language
 */
public record LanguageResponse(
    UUID id,
    String code,
    String name,
    String nativeName,
    String family,
    boolean active,
    boolean rightToLeft,
    Instant createdAt
) {}
