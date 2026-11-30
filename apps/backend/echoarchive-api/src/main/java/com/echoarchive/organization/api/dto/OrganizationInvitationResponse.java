package com.echoarchive.organization.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for organization invitation
 */
public record OrganizationInvitationResponse(
    UUID id,
    UUID organizationId,
    String invitedEmail,
    UUID roleId,
    String roleName,
    String status,
    Instant expiresAt,
    Instant createdAt
) {
}