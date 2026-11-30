package com.echoarchive.organization.api.dto;

import java.util.List;

/**
 * DTO for user permissions
 */
public record UserPermissionsResponse(
    List<String> permissions
) {
}