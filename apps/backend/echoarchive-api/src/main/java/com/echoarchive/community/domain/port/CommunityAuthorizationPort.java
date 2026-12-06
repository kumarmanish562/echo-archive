package com.echoarchive.community.domain.port;

import org.springframework.security.core.Authentication;

import java.util.UUID;

/**
 * Authorization port enforcing tenant isolation, archive record access, granular
 * community permissions, and reviewer/moderator eligibility.
 */
public interface CommunityAuthorizationPort {

    boolean isPlatformAdmin(Authentication authentication);

    void assertUserActive(UUID userId);

    boolean hasOrganizationPermission(UUID userId, UUID organizationId, String permissionCode, boolean isPlatformAdmin);

    void assertCanAccessArchiveRecord(UUID userId, UUID archiveRecordId, boolean isPlatformAdmin);

    void assertCanCreateInRecord(UUID userId, UUID archiveRecordId, String permissionCode, boolean isPlatformAdmin);

    void assertCanReviewOrganization(UUID userId, UUID organizationId, boolean isPlatformAdmin);

    void assertCanModerateOrganization(UUID userId, UUID organizationId, boolean isPlatformAdmin);

    boolean isMemberOfOrganization(UUID userId, UUID organizationId);
}
