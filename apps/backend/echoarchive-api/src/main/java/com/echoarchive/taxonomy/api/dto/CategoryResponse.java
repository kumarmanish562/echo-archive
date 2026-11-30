package com.echoarchive.taxonomy.api.dto;

import java.util.UUID;

/**
 * DTO for archive category
 */
public record CategoryResponse(
    UUID id,
    String code,
    String name,
    String description,
    boolean active,
    int sortOrder
) {
}