package com.echoarchive.taxonomy.api.dto;

import java.util.UUID;

/**
 * DTO for language
 */
public record LanguageResponse(
    UUID id,
    String code,
    String name,
    String nativeName,
    String description,
    boolean active,
    String script,
    String region
) {
}