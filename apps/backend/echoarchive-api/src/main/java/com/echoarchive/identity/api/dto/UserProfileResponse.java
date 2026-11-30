package com.echoarchive.identity.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for user profile response
 */
public record UserProfileResponse(
    UUID id,
    String displayName,
    String email,
    String preferredLanguage,
    String status,
    Instant createdAt,
    Instant lastLoginAt
) {
}