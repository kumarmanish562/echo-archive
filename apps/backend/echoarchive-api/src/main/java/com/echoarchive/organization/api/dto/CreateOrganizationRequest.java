package com.echoarchive.organization.api.dto;

/**
 * DTO for creating organization
 */
public record CreateOrganizationRequest(
    String name,
    String description
) {
}