package com.echoarchive.organization.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for organization response
 */
public record OrganizationResponse(
    UUID id,
    String name,
    String slug,
    String description,
    String status,
    Instant createdAt
) {
}