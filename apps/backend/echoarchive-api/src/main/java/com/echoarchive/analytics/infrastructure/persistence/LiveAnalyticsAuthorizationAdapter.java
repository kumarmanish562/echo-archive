package com.echoarchive.analytics.infrastructure.persistence;

import com.echoarchive.analytics.domain.model.AnalyticsEnums.AnalyticsScope;
import com.echoarchive.analytics.domain.model.AnalyticsModels.ReportJob;
import com.echoarchive.analytics.domain.port.AnalyticsAuthorizationPort;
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
public class LiveAnalyticsAuthorizationAdapter implements AnalyticsAuthorizationPort {

    private final UserProfileRepository userProfileRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final JdbcTemplate jdbc;

    public LiveAnalyticsAuthorizationAdapter(
        UserProfileRepository userProfileRepository,
        OrganizationMembershipRepository membershipRepository,
        JdbcTemplate jdbc
    ) {
        this.userProfileRepository = userProfileRepository;
        this.membershipRepository = membershipRepository;
        this.jdbc = jdbc;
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
            throw new AccessDeniedException("Inactive or suspended user cannot access analytics");
        }
    }

    @Override
    public void assertPermission(UUID userId, UUID organizationId, String permissionCode, boolean platformAdmin) {
        assertUserActive(userId);
        if (platformAdmin) {
            return;
        }
        if ("analytics.public.read".equals(permissionCode)) {
            return;
        }
        if (organizationId == null) {
            throw new AccessDeniedException("Missing required platform permission: " + permissionCode);
        }
        var membership = membershipRepository.findByOrganizationIdAndUserId(organizationId, userId);
        if (membership.isEmpty() || membership.get().getStatus() != OrganizationMembership.Status.ACTIVE) {
            throw new AccessDeniedException("Active membership in organization required for analytics access");
        }
        Integer cnt = jdbc.queryForObject(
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
            throw new AccessDeniedException("Insufficient permissions: " + permissionCode);
        }
    }

    @Override
    public void assertReportDownloadAuthorized(UUID userId, ReportJob job, boolean platformAdmin) {
        assertUserActive(userId);
        if (platformAdmin) {
            return;
        }
        if (job.scopeType() == AnalyticsScope.PLATFORM) {
            throw new AccessDeniedException("Platform report access requires platform administrator permission");
        }
        if (job.scopeType() == AnalyticsScope.ORGANIZATION) {
            assertPermission(userId, job.organizationId(), "analytics.export", false);
            return;
        }
        assertPermission(userId, null, "analytics.public.read", false);
    }
}
