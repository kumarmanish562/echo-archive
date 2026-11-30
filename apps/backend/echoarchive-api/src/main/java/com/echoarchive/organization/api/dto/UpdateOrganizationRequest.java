package com.echoarchive.organization.api.dto;

/**
 * DTO for updating organization
 */
public record UpdateOrganizationRequest(
    String name,
    String description
) {
}