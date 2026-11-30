package com.echoarchive.organization.api.dto;

import java.util.UUID;

/**
 * DTO for organization role
 */
public record OrganizationRoleResponse(
    UUID id,
    String name,
    String code,
    String description
) {
}