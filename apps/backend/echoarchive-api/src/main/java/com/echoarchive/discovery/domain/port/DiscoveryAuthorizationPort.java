package com.echoarchive.discovery.domain.port;

import com.echoarchive.discovery.domain.model.GeographicModels.ViewerContext;
import org.springframework.security.core.Authentication;

import java.util.UUID;

/**
 * Authorization boundary for Cultural Discovery, Location Governance, and Relationship Reviews.
 */
public interface DiscoveryAuthorizationPort {

    boolean isPlatformAdmin(Authentication authentication);

    ViewerContext buildViewerContext(UUID userId, boolean platformAdmin);

    void assertUserActive(UUID userId);

    boolean canAccessRecord(UUID userId, UUID archiveRecordId, boolean platformAdmin);

    void assertRecordPermission(UUID userId, UUID archiveRecordId, String permissionCode, boolean platformAdmin);

    void assertOrganizationPermission(UUID userId, UUID organizationId, String permissionCode, boolean platformAdmin);

    boolean canGovernLocation(UUID userId, UUID organizationId, UUID collectionId, boolean platformAdmin);
}
