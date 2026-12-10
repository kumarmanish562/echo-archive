package com.echoarchive.interoperability.infrastructure.persistence;

import com.echoarchive.identity.domain.model.UserProfile;
import com.echoarchive.identity.domain.repository.UserProfileRepository;
import com.echoarchive.interoperability.domain.port.InteroperabilityAuthorizationPort;
import com.echoarchive.organization.domain.model.OrganizationMembership;
import com.echoarchive.organization.domain.repository.OrganizationMembershipRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class LiveInteroperabilityAuthorizationAdapter implements InteroperabilityAuthorizationPort {

    private final UserProfileRepository userProfileRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final JdbcTemplate jdbcTemplate;

    public LiveInteroperabilityAuthorizationAdapter(
        UserProfileRepository userProfileRepository,
        OrganizationMembershipRepository membershipRepository,
        JdbcTemplate jdbcTemplate
    ) {
        this.userProfileRepository = userProfileRepository;
        this.membershipRepository = membershipRepository;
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
            throw new AccessDeniedException("Inactive or suspended user cannot access interoperability workflows");
        }
    }

    @Override
    public void assertOrganizationPermission(UUID userId, UUID organizationId, String permissionCode, boolean platformAdmin) {
        assertUserActive(userId);
        if (platformAdmin) return;
        if (organizationId == null) {
            throw new AccessDeniedException("Organization context required for permission: " + permissionCode);
        }
        var membership = membershipRepository.findByOrganizationIdAndUserId(organizationId, userId)
            .orElseThrow(() -> new AccessDeniedException("User is not a member of organization: " + organizationId));
        if (membership.getStatus() != OrganizationMembership.Status.ACTIVE) {
            throw new AccessDeniedException("Organization membership is not active");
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
            throw new AccessDeniedException("Missing required integration permission: " + permissionCode);
        }
    }

    @Override
    public boolean hasOrganizationMembership(UUID userId, UUID organizationId) {
        if (userId == null || organizationId == null) return false;
        return membershipRepository.findByOrganizationIdAndUserId(organizationId, userId)
            .map(m -> m.getStatus() == OrganizationMembership.Status.ACTIVE)
            .orElse(false);
    }
}
