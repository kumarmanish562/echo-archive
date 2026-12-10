package com.echoarchive.interoperability.domain.port;

import org.springframework.security.core.Authentication;

import java.util.UUID;

public interface InteroperabilityAuthorizationPort {

    boolean isPlatformAdmin(Authentication authentication);

    void assertUserActive(UUID userId);

    void assertOrganizationPermission(UUID userId, UUID organizationId, String permissionCode, boolean platformAdmin);

    boolean hasOrganizationMembership(UUID userId, UUID organizationId);
}
