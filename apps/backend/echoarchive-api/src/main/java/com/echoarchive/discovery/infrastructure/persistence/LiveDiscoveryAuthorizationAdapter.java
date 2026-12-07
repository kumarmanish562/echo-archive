package com.echoarchive.discovery.infrastructure.persistence;

import com.echoarchive.archive.domain.model.ArchiveRecord;
import com.echoarchive.archive.domain.repository.ArchiveRecordRepository;
import com.echoarchive.collection.domain.repository.AccessControlRepository;
import com.echoarchive.discovery.domain.model.GeographicModels.ViewerContext;
import com.echoarchive.discovery.domain.port.DiscoveryAuthorizationPort;
import com.echoarchive.identity.domain.model.UserProfile;
import com.echoarchive.identity.domain.repository.UserProfileRepository;
import com.echoarchive.organization.domain.model.OrganizationMembership;
import com.echoarchive.organization.domain.repository.OrganizationMembershipRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class LiveDiscoveryAuthorizationAdapter implements DiscoveryAuthorizationPort {

    private final UserProfileRepository userProfileRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final ArchiveRecordRepository archiveRecordRepository;
    private final AccessControlRepository accessControlRepository;
    private final JdbcTemplate jdbcTemplate;

    public LiveDiscoveryAuthorizationAdapter(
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
    public ViewerContext buildViewerContext(UUID userId, boolean platformAdmin) {
        if (userId == null) {
            return new ViewerContext(null, platformAdmin, List.of(), List.of());
        }
        List<UUID> activeOrgs = jdbcTemplate.queryForList(
            "SELECT organization_id FROM organization_memberships WHERE user_id = ? AND status = 'ACTIVE'",
            UUID.class,
            userId
        );
        List<UUID> governanceOrgs = jdbcTemplate.queryForList(
            """
            SELECT om.organization_id FROM organization_memberships om
            JOIN roles r ON r.id = om.role_id
            WHERE om.user_id = ? AND om.status = 'ACTIVE'
              AND r.code IN ('OWNER', 'ORG_ADMIN', 'ARCHIVE_MANAGER')
            """,
            UUID.class,
            userId
        );
        return new ViewerContext(userId, platformAdmin, activeOrgs, governanceOrgs);
    }

    @Override
    public void assertUserActive(UUID userId) {
        if (userId == null) {
            throw new AccessDeniedException("Authentication required");
        }
        Optional<UserProfile> profile = userProfileRepository.findById(userId);
        if (profile.isPresent() && (profile.get().getStatus() == UserProfile.Status.SUSPENDED
            || profile.get().getStatus() == UserProfile.Status.DEACTIVATED)) {
            throw new AccessDeniedException("Inactive or suspended user cannot access cultural discovery");
        }
    }

    @Override
    public boolean canAccessRecord(UUID userId, UUID archiveRecordId, boolean platformAdmin) {
        assertUserActive(userId);
        if (platformAdmin) return true;
        ArchiveRecord rec = archiveRecordRepository.findById(archiveRecordId).orElse(null);
        if (rec == null || rec.getStatus() == ArchiveRecord.Status.REJECTED || rec.getStatus() == ArchiveRecord.Status.ARCHIVED) {
            return false;
        }
        if (rec.getVisibility() == ArchiveRecord.Visibility.PUBLIC && rec.getStatus() == ArchiveRecord.Status.PUBLISHED) {
            return true;
        }
        var membership = membershipRepository.findByOrganizationIdAndUserId(rec.getOrganizationId(), userId);
        boolean activeMember = membership.isPresent() && membership.get().getStatus() == OrganizationMembership.Status.ACTIVE;
        if (rec.getVisibility() == ArchiveRecord.Visibility.ORGANIZATION && activeMember) {
            return true;
        }
        if (rec.getCollectionId() != null && accessControlRepository.canUserViewCollection(userId, rec.getCollectionId())) {
            return true;
        }
        return canGovernLocation(userId, rec.getOrganizationId(), rec.getCollectionId(), false);
    }

    @Override
    public void assertRecordPermission(UUID userId, UUID archiveRecordId, String permissionCode, boolean platformAdmin) {
        assertUserActive(userId);
        if (platformAdmin) return;
        ArchiveRecord rec = archiveRecordRepository.findById(archiveRecordId)
            .orElseThrow(() -> new AccessDeniedException("Archive record not accessible: " + archiveRecordId));
        if (!canAccessRecord(userId, archiveRecordId, false)) {
            throw new AccessDeniedException("User lacks access to archive record: " + archiveRecordId);
        }
        assertOrganizationPermission(userId, rec.getOrganizationId(), permissionCode, false);
    }

    @Override
    public void assertOrganizationPermission(UUID userId, UUID organizationId, String permissionCode, boolean platformAdmin) {
        assertUserActive(userId);
        if (platformAdmin) return;
        if (organizationId == null) {
            throw new AccessDeniedException("Organization context required for permission: " + permissionCode);
        }
        var membership = membershipRepository.findByOrganizationIdAndUserId(organizationId, userId);
        if (membership.isEmpty() || membership.get().getStatus() != OrganizationMembership.Status.ACTIVE) {
            throw new AccessDeniedException("Active organization membership required");
        }
        Integer cnt = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*) FROM role_permissions rp
            JOIN permissions p ON p.id = rp.permission_id
            WHERE rp.role_id = ? AND p.code = ?
            """,
            Integer.class,
            membership.get().getRoleId(),
            permissionCode
        );
        if (cnt == null || cnt == 0) {
            throw new AccessDeniedException("Missing required discovery permission: " + permissionCode);
        }
    }

    @Override
    public boolean canGovernLocation(UUID userId, UUID organizationId, UUID collectionId, boolean platformAdmin) {
        if (platformAdmin) return true;
        if (userId == null) return false;
        if (organizationId != null) {
            Integer steward = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM organization_memberships om
                JOIN roles r ON r.id = om.role_id
                WHERE om.organization_id = ? AND om.user_id = ? AND om.status = 'ACTIVE'
                  AND r.code IN ('OWNER', 'ORG_ADMIN', 'ARCHIVE_MANAGER')
                """,
                Integer.class,
                organizationId,
                userId
            );
            if (steward != null && steward > 0) return true;
        }
        return collectionId != null
            && accessControlRepository.canUserUpdateCollection(userId, collectionId);
    }
}
