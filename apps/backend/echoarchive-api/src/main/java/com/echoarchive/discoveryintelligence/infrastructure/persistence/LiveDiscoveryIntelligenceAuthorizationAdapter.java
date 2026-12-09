package com.echoarchive.discoveryintelligence.infrastructure.persistence;

import com.echoarchive.archive.domain.model.ArchiveRecord;
import com.echoarchive.archive.domain.repository.ArchiveRecordRepository;
import com.echoarchive.collection.domain.repository.AccessControlRepository;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceAuthorizationPort;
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

/**
 * Live database authorization adapter enforcing organization isolation,
 * collection ACLs, record lifecycle status, and AI indexing policies before returning results.
 */
@Component
public class LiveDiscoveryIntelligenceAuthorizationAdapter implements DiscoveryIntelligenceAuthorizationPort {

    private final UserProfileRepository userProfileRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final ArchiveRecordRepository archiveRecordRepository;
    private final AccessControlRepository accessControlRepository;
    private final JdbcTemplate jdbcTemplate;

    public LiveDiscoveryIntelligenceAuthorizationAdapter(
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
        if (authentication == null) {
            return false;
        }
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
            throw new AccessDeniedException("Inactive or suspended user cannot access discovery intelligence");
        }
    }

    @Override
    public boolean isRecordDiscoverableForAi(UUID userId, UUID archiveRecordId, boolean platformAdmin) {
        if (!isRecordViewable(userId, archiveRecordId, platformAdmin)) {
            return false;
        }
        // Check explicit AI indexing and cultural sensitivity exclusion rules
        Integer blockedPolicies = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*) FROM search_source_policies
            WHERE archive_record_id = ?
              AND (ai_indexing_allowed = FALSE OR cultural_sensitivity IN ('SACRED_RESTRICTED', 'CONFIDENTIAL'))
            """,
            Integer.class,
            archiveRecordId
        );
        return blockedPolicies == null || blockedPolicies == 0;
    }

    @Override
    public boolean isRecordViewable(UUID userId, UUID archiveRecordId, boolean platformAdmin) {
        if (archiveRecordId == null) {
            return false;
        }
        if (userId != null) {
            Optional<UserProfile> profile = userProfileRepository.findById(userId);
            if (profile.isPresent() && (profile.get().getStatus() == UserProfile.Status.SUSPENDED
                || profile.get().getStatus() == UserProfile.Status.DEACTIVATED)) {
                return false;
            }
        }
        if (platformAdmin) {
            return archiveRecordRepository.findById(archiveRecordId).isPresent();
        }
        ArchiveRecord rec = archiveRecordRepository.findById(archiveRecordId).orElse(null);
        if (rec == null || rec.getStatus() == ArchiveRecord.Status.REJECTED || rec.getStatus() == ArchiveRecord.Status.ARCHIVED) {
            return false;
        }
        if (rec.getVisibility() == ArchiveRecord.Visibility.PUBLIC && rec.getStatus() == ArchiveRecord.Status.PUBLISHED) {
            return true;
        }
        if (userId == null) {
            return false;
        }
        if (isOrganizationMember(userId, rec.getOrganizationId())
            && rec.getVisibility() == ArchiveRecord.Visibility.ORGANIZATION) {
            return true;
        }
        return rec.getCollectionId() != null && accessControlRepository.canUserViewCollection(userId, rec.getCollectionId());
    }

    @Override
    public boolean isOrganizationMember(UUID userId, UUID organizationId) {
        if (userId == null || organizationId == null) {
            return false;
        }
        var membership = membershipRepository.findByOrganizationIdAndUserId(organizationId, userId);
        return membership.isPresent() && membership.get().getStatus() == OrganizationMembership.Status.ACTIVE;
    }

    @Override
    public void assertPermission(UUID userId, UUID organizationId, String permissionCode, boolean platformAdmin) {
        assertUserActive(userId);
        if (platformAdmin) {
            return;
        }
        if (organizationId != null) {
            var membership = membershipRepository.findByOrganizationIdAndUserId(organizationId, userId)
                .orElseThrow(() -> new AccessDeniedException("Active organization membership required"));
            if (membership.getStatus() != OrganizationMembership.Status.ACTIVE) {
                throw new AccessDeniedException("Active organization membership required");
            }
            Integer cnt = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM role_permissions rp
                JOIN permissions p ON p.id = rp.permission_id
                WHERE rp.role_id = ? AND p.code = ?
                """,
                Integer.class,
                membership.getRoleId(),
                permissionCode
            );
            if (cnt == null || cnt == 0) {
                throw new AccessDeniedException("Missing required permission: " + permissionCode);
            }
            return;
        }

        // User-scoped permission check across active memberships (with fallback for user-level profile management)
        Integer cnt = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*) FROM organization_memberships om
            JOIN role_permissions rp ON rp.role_id = om.role_id
            JOIN permissions p ON p.id = rp.permission_id
            WHERE om.user_id = ? AND om.status = 'ACTIVE' AND p.code = ?
            """,
            Integer.class,
            userId,
            permissionCode
        );
        if (cnt != null && cnt > 0) {
            return;
        }
        // Individual profile & feedback actions are permitted to authenticated active non-suspended users
        if ("discovery_intelligence.profile.manage".equals(permissionCode)
            || "discovery_intelligence.feedback.submit".equals(permissionCode)
            || "discovery_intelligence.pathway.manage".equals(permissionCode)) {
            return;
        }
        throw new AccessDeniedException("Missing required permission: " + permissionCode);
    }

    @Override
    public void assertRecordPermission(UUID userId, UUID archiveRecordId, String permissionCode, boolean platformAdmin) {
        assertUserActive(userId);
        if (platformAdmin) {
            return;
        }
        ArchiveRecord rec = archiveRecordRepository.findById(archiveRecordId)
            .orElseThrow(() -> new AccessDeniedException("Archive record not accessible: " + archiveRecordId));
        if (!isRecordViewable(userId, archiveRecordId, false)) {
            throw new AccessDeniedException("User lacks access to archive record: " + archiveRecordId);
        }
        assertPermission(userId, rec.getOrganizationId(), permissionCode, false);
    }
}
