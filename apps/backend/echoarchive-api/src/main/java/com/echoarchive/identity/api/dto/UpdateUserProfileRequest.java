package com.echoarchive.identity.api.dto;

/**
 * DTO for updating user profile
 */
public record UpdateUserProfileRequest(
    String displayName,
    String preferredLanguage,
    String biography,
    String country,
    String region
) {
}