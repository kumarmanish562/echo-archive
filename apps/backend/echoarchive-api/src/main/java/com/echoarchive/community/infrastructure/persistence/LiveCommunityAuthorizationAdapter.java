package com.echoarchive.community.infrastructure.persistence;

import com.echoarchive.archive.domain.model.ArchiveRecord;
import com.echoarchive.archive.domain.repository.ArchiveRecordRepository;
import com.echoarchive.collection.domain.repository.AccessControlRepository;
import com.echoarchive.community.domain.port.CommunityAuthorizationPort;
import com.echoarchive.identity.domain.model.UserProfile;
import com.echoarchive.identity.domain.repository.UserProfileRepository;
import com.echoarchive.organization.domain.model.OrganizationMembership;
import com.echoarchive.organization.domain.repository.OrganizationMembershipRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class LiveCommunityAuthorizationAdapter implements CommunityAuthorizationPort {

    private final UserProfileRepository userProfileRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final ArchiveRecordRepository archiveRecordRepository;
    private final AccessControlRepository accessControlRepository;
    private final JdbcTemplate jdbcTemplate;

    public LiveCommunityAuthorizationAdapter(
        UserProfileRepository userProfileRepository,
        OrganizationMembershipRepository membershipRepository,
        ArchiveRecordRepository archiveRecordRepository,
        AccessControlRepository accessControlRepository,
        JdbcTemplate jdbcTemplate
    ) {
        this.userProfileRepository = userProfileRepository;
        this.membershipRepository = membershipRepository;
        this.archiveRecordRepository = archiveRecordRepository;
        this.accessControlRepository = accessControlRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean isPlatformAdmin(Authentication authentication) {
        if (authentication == null) return false;
        return authentication.getAuthorities().stream()
            .anyMatch(a -> "PLATFORM_ADMIN".equals(a.getAuthority()) || "ROLE_PLATFORM_ADMIN".equals(a.getAuthority()));
    }

    @Override
    public void assertUserActive(UUID userId) {
        if (userId == null) {
            throw new AccessDeniedException("Authentication required");
        }
        Optional<UserProfile> profile = userProfileRepository.findById(userId);
        if (profile.isPresent() && (profile.get().getStatus() == UserProfile.Status.SUSPENDED
            || profile.get().getStatus() == UserProfile.Status.DEACTIVATED)) {
            throw new AccessDeniedException("Inactive or suspended user cannot access community collaboration");
        }
    }

    @Override
    public boolean hasOrganizationPermission(UUID userId, UUID organizationId, String permissionCode, boolean isPlatformAdmin) {
        assertUserActive(userId);
        if (isPlatformAdmin) return true;
        if (organizationId == null) return false;
        var membershipOpt = membershipRepository.findByOrganizationIdAndUserId(organizationId, userId);
        if (membershipOpt.isEmpty() || membershipOpt.get().getStatus() != OrganizationMembership.Status.ACTIVE) {
            return false;
        }
        Integer cnt = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*) FROM role_permissions rp
            JOIN permissions p ON p.id = rp.permission_id
            WHERE rp.role_id = ? AND p.code = ?
            """,
            Integer.class,
            membershipOpt.get().getRoleId(),
            permissionCode
        );
        return cnt != null && cnt > 0;
    }

    @Override
    public void assertCanAccessArchiveRecord(UUID userId, UUID archiveRecordId, boolean isPlatformAdmin) {
        assertUserActive(userId);
        ArchiveRecord record = archiveRecordRepository.findById(archiveRecordId)
            .orElseThrow(() -> new IllegalArgumentException("Archive record not found: " + archiveRecordId));
        if (isPlatformAdmin) return;
        if (record.getStatus() == ArchiveRecord.Status.ARCHIVED || record.getStatus() == ArchiveRecord.Status.REJECTED) {
            throw new AccessDeniedException("Archived or rejected records cannot be annotated or discussed publicly");
        }
        if (record.getVisibility() == ArchiveRecord.Visibility.PUBLIC && record.getStatus() == ArchiveRecord.Status.PUBLISHED) {
            return;
        }
        if (record.getVisibility() == ArchiveRecord.Visibility.ORGANIZATION
            && isMemberOfOrganization(userId, record.getOrganizationId())) {
            return;
        }
        if (record.getCollectionId() != null && accessControlRepository.canUserViewCollection(userId, record.getCollectionId())) {
            return;
        }
        throw new AccessDeniedException("User lacks access to archive record " + archiveRecordId);
    }

    @Override
    public void assertCanCreateInRecord(UUID userId, UUID archiveRecordId, String permissionCode, boolean isPlatformAdmin) {
        assertCanAccessArchiveRecord(userId, archiveRecordId, isPlatformAdmin);
        if (isPlatformAdmin) return;
        ArchiveRecord record = archiveRecordRepository.findById(archiveRecordId)
            .orElseThrow(() -> new IllegalArgumentException("Archive record not found: " + archiveRecordId));
        // Authenticated contributor in org with permission, OR authenticated user collaborating on PUBLIC PUBLISHED archive
        if (isMemberOfOrganization(userId, record.getOrganizationId())) {
            if (!hasOrganizationPermission(userId, record.getOrganizationId(), permissionCode, false)) {
                throw new AccessDeniedException("User lacks permission " + permissionCode);
            }
            return;
        }
        if (record.getVisibility() != ArchiveRecord.Visibility.PUBLIC || record.getStatus() != ArchiveRecord.Status.PUBLISHED) {
            throw new AccessDeniedException("Cross-organization access denied for private record");
        }
    }

    @Override
    public void assertCanReviewOrganization(UUID userId, UUID organizationId, boolean isPlatformAdmin) {
        assertUserActive(userId);
        if (isPlatformAdmin) return;
        if (organizationId == null || !hasOrganizationPermission(userId, organizationId, "community.contribution.review", false)) {
            throw new AccessDeniedException("User lacks community.contribution.review permission for organization " + organizationId);
        }
    }

    @Override
    public void assertCanModerateOrganization(UUID userId, UUID organizationId, boolean isPlatformAdmin) {
        assertUserActive(userId);
        if (isPlatformAdmin) return;
        if (organizationId == null || !hasOrganizationPermission(userId, organizationId, "community.moderation.review", false)) {
            throw new AccessDeniedException("User lacks moderation permission for organization " + organizationId);
        }
    }

    @Override
    public boolean isMemberOfOrganization(UUID userId, UUID organizationId) {
        if (userId == null || organizationId == null) return false;
        return membershipRepository.findByOrganizationIdAndUserId(organizationId, userId)
            .map(m -> m.getStatus() == OrganizationMembership.Status.ACTIVE)
            .orElse(false);
    }
}
