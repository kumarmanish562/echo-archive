package com.echoarchive.discoveryintelligence.domain.port;

import org.springframework.security.core.Authentication;

import java.util.UUID;

/**
 * Live backend authorization and cultural governance port for Advanced AI Discovery Intelligence.
 * Evaluates live membership, record visibility, collection ACLs, AI indexing consent, and disclosure policy.
 */
public interface DiscoveryIntelligenceAuthorizationPort {

    boolean isPlatformAdmin(Authentication authentication);

    void assertUserActive(UUID userId);

    boolean isRecordDiscoverableForAi(UUID userId, UUID archiveRecordId, boolean platformAdmin);

    boolean isRecordViewable(UUID userId, UUID archiveRecordId, boolean platformAdmin);

    boolean isOrganizationMember(UUID userId, UUID organizationId);

    void assertPermission(UUID userId, UUID organizationId, String permissionCode, boolean platformAdmin);

    void assertRecordPermission(UUID userId, UUID archiveRecordId, String permissionCode, boolean platformAdmin);
}
