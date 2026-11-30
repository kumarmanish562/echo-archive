package com.echoarchive.identity.api.dto;

import java.util.List;
import java.util.UUID;

/**
 * DTO for authentication context response
 */
public record AuthContextResponse(
    UserContext user,
    List<OrganizationContext> organizations
) {
    public record UserContext(
        UUID id,
        String displayName,
        String email,
        String status
    ) {}
    
    public record OrganizationContext(
        UUID id,
        String name,
        String role,
        String status
    ) {}
}