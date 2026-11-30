package com.echoarchive.organization.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for organization member
 */
public record OrganizationMemberResponse(
    UUID id,
    UUID userId,
    String displayName,
    String email,
    UUID roleId,
    String roleName,
    String status,
    Instant joinedAt
) {
}