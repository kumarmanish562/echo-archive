package com.echoarchive.organization.application;

import com.echoarchive.identity.api.dto.AuthContextResponse;
import com.echoarchive.identity.domain.model.UserProfile;
import com.echoarchive.identity.domain.repository.UserProfileRepository;
import com.echoarchive.organization.api.dto.*;
import com.echoarchive.organization.domain.model.*;
import com.echoarchive.organization.domain.repository.*;
import com.echoarchive.authorization.domain.model.Role;
import com.echoarchive.authorization.domain.repository.RoleRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Organization service for managing organizations, members, and invitations
 */
@Service
@Transactional
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final OrganizationInvitationRepository invitationRepository;
    private final UserProfileRepository userProfileRepository;
    private final RoleRepository roleRepository;

    public OrganizationService(
        OrganizationRepository organizationRepository,
        OrganizationMembershipRepository membershipRepository,
        OrganizationInvitationRepository invitationRepository,
        UserProfileRepository userProfileRepository,
        RoleRepository roleRepository
    ) {
        this.organizationRepository = organizationRepository;
        this.membershipRepository = membershipRepository;
        this.invitationRepository = invitationRepository;
        this.userProfileRepository = userProfileRepository;
        this.roleRepository = roleRepository;
    }

    public OrganizationResponse createOrganization(UUID userId, CreateOrganizationRequest request) {
        var user = userProfileRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        var organization = Organization.builder()
            .name(request.name())
            .slug(generateSlug(request.name()))
            .description(request.description())
            .createdById(userId)
            .build();

        var savedOrganization = organizationRepository.save(organization);

        // Create owner membership
        var ownerRole = roleRepository.findByCode("OWNER")
            .orElseThrow(() -> new IllegalStateException("OWNER role not found"));

        var membership = OrganizationMembership.builder()
            .organizationId(savedOrganization.getId())
            .userId(userId)
            .roleId(ownerRole.getId())
            .status(OrganizationMembership.Status.ACTIVE)
            .joinedAt(Instant.now())
            .build();

        membershipRepository.save(membership);

        return toResponse(savedOrganization);
    }

    public OrganizationResponse[] listUserOrganizations(UUID userId) {
        var organizations = organizationRepository.findByUserId(userId);
        return organizations.stream()
            .map(this::toResponse)
            .toArray(OrganizationResponse[]::new);
    }

    public OrganizationResponse getOrganization(UUID id) {
        var organization = organizationRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Organization not found: " + id));
        return toResponse(organization);
    }

    public OrganizationResponse updateOrganization(UUID id, UUID userId, UpdateOrganizationRequest request) {
        var organization = organizationRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Organization not found: " + id));

        // Check if user is member with UPDATE permission
        verifyMembership(organization.getId(), userId, "ORGANIZATION_MANAGE_SETTINGS");

        var updatedOrganization = Organization.builder()
            .id(organization.getId())
            .name(request.name() != null ? request.name() : organization.getName())
            .slug(organization.getSlug())
            .description(request.description() != null ? request.description() : organization.getDescription())
            .status(organization.getStatus())
            .createdById(organization.getCreatedById())
            .createdAt(organization.getCreatedAt())
            .updatedAt(Instant.now())
            .build();

        var savedOrganization = organizationRepository.save(updatedOrganization);
        return toResponse(savedOrganization);
    }

    public OrganizationMemberResponse[] listMembers(UUID organizationId) {
        var organization = organizationRepository.findById(organizationId)
            .orElseThrow(() -> new IllegalArgumentException("Organization not found: " + organizationId));

        var memberships = membershipRepository.findByOrganizationId(organizationId);

        return memberships.stream()
            .map(this::toMemberResponse)
            .toArray(OrganizationMemberResponse[]::new);
    }

    public OrganizationInvitationResponse inviteMember(
        UUID organizationId,
        UUID inviterId,
        InviteMemberRequest request
    ) {
        var organization = organizationRepository.findById(organizationId)
            .orElseThrow(() -> new IllegalArgumentException("Organization not found: " + organizationId));

        // Check if inviter has permission
        verifyMembership(organizationId, inviterId, "ORGANIZATION_MANAGE_MEMBERS");

        var role = roleRepository.findByCode(request.roleName())
            .orElseThrow(() -> new IllegalArgumentException("Role not found: " + request.roleName()));

        var invitation = OrganizationInvitation.builder()
            .organizationId(organizationId)
            .invitedEmail(request.email())
            .roleId(role.getId())
            .tokenHash(generateInvitationToken())
            .expiresAt(Instant.now().plus(java.time.Duration.ofDays(7)))
            .createdById(inviterId)
            .build();

        var savedInvitation = invitationRepository.save(invitation);

        return toInvitationResponse(savedInvitation);
    }

    public OrganizationInvitationResponse[] listInvitations(UUID organizationId) {
        var organization = organizationRepository.findById(organizationId)
            .orElseThrow(() -> new IllegalArgumentException("Organization not found: " + organizationId));

        var invitations = invitationRepository.findByOrganizationId(organizationId);

        return invitations.stream()
            .map(this::toInvitationResponse)
            .toArray(OrganizationInvitationResponse[]::new);
    }

    public void revokeInvitation(UUID organizationId, UUID invitationId, UUID userId) {
        var organization = organizationRepository.findById(organizationId)
            .orElseThrow(() -> new IllegalArgumentException("Organization not found: " + organizationId));

        // Check if user has permission
        verifyMembership(organizationId, userId, "ORGANIZATION_MANAGE_MEMBERS");

        var invitation = invitationRepository.findById(invitationId)
            .orElseThrow(() -> new IllegalArgumentException("Invitation not found: " + invitationId));

        if (!invitation.getOrganizationId().equals(organizationId)) {
            throw new AccessDeniedException("Invitation does not belong to this organization");
        }

        invitationRepository.delete(invitation);
    }

    public AuthContextResponse.OrganizationContext acceptInvitation(String token) {
        var invitation = invitationRepository.findByTokenHash(token)
            .orElseThrow(() -> new IllegalArgumentException("Invalid invitation token"));

        if (invitation.getStatus() != OrganizationInvitation.Status.PENDING) {
            throw new IllegalArgumentException("Invitation is no longer pending");
        }

        if (Instant.now().isAfter(invitation.getExpiresAt())) {
            throw new IllegalArgumentException("Invitation has expired");
        }

        // For now, we'll create a placeholder response
        // In production, you would verify the token recipient and create membership
        var organization = organizationRepository.findById(invitation.getOrganizationId())
            .orElseThrow(() -> new IllegalArgumentException("Organization not found"));

        return new AuthContextResponse.OrganizationContext(
            organization.getId(),
            organization.getName(),
            "PENDING",
            "PENDING"
        );
    }

    public void updateMemberRole(UUID organizationId, UUID memberId, UUID userId, UpdateMemberRoleRequest request) {
        var organization = organizationRepository.findById(organizationId)
            .orElseThrow(() -> new IllegalArgumentException("Organization not found: " + organizationId));

        // Check if updater has permission
        verifyMembership(organizationId, userId, "ORGANIZATION_MANAGE_MEMBERS");

        var membership = membershipRepository.findById(memberId)
            .orElseThrow(() -> new IllegalArgumentException("Membership not found: " + memberId));

        if (!membership.getOrganizationId().equals(organizationId)) {
            throw new AccessDeniedException("Membership does not belong to this organization");
        }

        var role = roleRepository.findByCode(request.roleName())
            .orElseThrow(() -> new IllegalArgumentException("Role not found: " + request.roleName()));

        var updatedMembership = OrganizationMembership.builder()
            .id(membership.getId())
            .organizationId(membership.getOrganizationId())
            .userId(membership.getUserId())
            .roleId(role.getId())
            .status(membership.getStatus())
            .joinedAt(membership.getJoinedAt())
            .createdAt(membership.getCreatedAt())
            .build();

        membershipRepository.save(updatedMembership);
    }

    public void removeMember(UUID organizationId, UUID memberId, UUID userId) {
        var organization = organizationRepository.findById(organizationId)
            .orElseThrow(() -> new IllegalArgumentException("Organization not found: " + organizationId));

        // Check if remover has permission
        verifyMembership(organizationId, userId, "ORGANIZATION_MANAGE_MEMBERS");

        var membership = membershipRepository.findById(memberId)
            .orElseThrow(() -> new IllegalArgumentException("Membership not found: " + memberId));

        if (!membership.getOrganizationId().equals(organizationId)) {
            throw new AccessDeniedException("Membership does not belong to this organization");
        }

        // Prevent removing self
        if (membership.getUserId().equals(userId)) {
            throw new IllegalArgumentException("Cannot remove self from organization");
        }

        var updatedMembership = OrganizationMembership.builder()
            .id(membership.getId())
            .organizationId(membership.getOrganizationId())
            .userId(membership.getUserId())
            .roleId(membership.getRoleId())
            .status(OrganizationMembership.Status.REMOVED)
            .joinedAt(membership.getJoinedAt())
            .createdAt(membership.getCreatedAt())
            .build();

        membershipRepository.save(updatedMembership);
    }

    public UserPermissionsResponse getUserPermissions(UUID organizationId, UUID userId) {
        var membership = membershipRepository.findByOrganizationIdAndUserId(organizationId, userId)
            .orElseThrow(() -> new IllegalArgumentException("User is not a member of this organization"));

        var permissions = roleRepository.findById(membership.getRoleId())
            .map(Role::getId)
            .stream()
            .map(this::getPermissionsForRole)
            .flatMap(List::stream)
            .collect(Collectors.toSet());

        return new UserPermissionsResponse(permissions.stream().toList());
    }

    public OrganizationRoleResponse[] listRoles(UUID organizationId) {
        var roles = roleRepository.findByScope(Role.Scope.ORGANIZATION);
        return roles.stream()
            .map(this::toRoleResponse)
            .toArray(OrganizationRoleResponse[]::new);
    }

    public UserPermissionsResponse getMemberPermissions(UUID organizationId, UUID memberId, UUID userId) {
        // Check if requester has permission
        verifyMembership(organizationId, userId, "ORGANIZATION_MANAGE_MEMBERS");

        var membership = membershipRepository.findById(memberId)
            .orElseThrow(() -> new IllegalArgumentException("Membership not found: " + memberId));

        if (!membership.getOrganizationId().equals(organizationId)) {
            throw new AccessDeniedException("Membership does not belong to this organization");
        }

        var permissions = roleRepository.findById(membership.getRoleId())
            .map(Role::getId)
            .stream()
            .map(this::getPermissionsForRole)
            .flatMap(List::stream)
            .collect(Collectors.toSet());

        return new UserPermissionsResponse(permissions.stream().toList());
    }

    private void verifyMembership(UUID organizationId, UUID userId, String requiredPermission) {
        var organization = organizationRepository.findById(organizationId)
            .orElseThrow(() -> new IllegalArgumentException("Organization not found: " + organizationId));

        var membership = membershipRepository.findByOrganizationIdAndUserId(organizationId, userId)
            .orElseThrow(() -> new AccessDeniedException("User is not a member of this organization"));

        var permissions = getPermissionsForRole(membership.getRoleId());

        if (!permissions.contains(requiredPermission)) {
            throw new AccessDeniedException("Insufficient permissions");
        }
    }

    private List<String> getPermissionsForRole(UUID roleId) {
        if (roleId == null) {
            return List.of();
        }
        return roleRepository.findById(roleId)
            .map(Role::getCode)
            .map(this::permissionsForRoleCode)
            .orElse(List.of("ORGANIZATION_VIEW"));
    }

    private List<String> permissionsForRoleCode(String roleCode) {
        if (roleCode == null) {
            return List.of("ORGANIZATION_VIEW");
        }
        return switch (roleCode) {
            case "PLATFORM_ADMIN", "OWNER", "ORG_ADMIN" -> List.of(
                "ORGANIZATION_VIEW",
                "ORGANIZATION_MANAGE_MEMBERS",
                "ORGANIZATION_MANAGE_SETTINGS"
            );
            case "ARCHIVE_MANAGER" -> List.of(
                "ORGANIZATION_VIEW",
                "ORGANIZATION_MANAGE_MEMBERS"
            );
            default -> List.of("ORGANIZATION_VIEW");
        };
    }

    private String generateSlug(String name) {
        return name.toLowerCase().replaceAll("[^a-z0-9-]", "-").replaceAll("-+", "-");
    }

    private String generateInvitationToken() {
        return java.util.UUID.randomUUID().toString();
    }

    private OrganizationResponse toResponse(Organization organization) {
        return new OrganizationResponse(
            organization.getId(),
            organization.getName(),
            organization.getSlug(),
            organization.getDescription(),
            organization.getStatus().name(),
            organization.getCreatedAt()
        );
    }

    private OrganizationMemberResponse toMemberResponse(OrganizationMembership membership) {
        var user = userProfileRepository.findById(membership.getUserId())
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + membership.getUserId()));

        var role = roleRepository.findById(membership.getRoleId())
            .orElseThrow(() -> new IllegalArgumentException("Role not found: " + membership.getRoleId()));

        return new OrganizationMemberResponse(
            membership.getId(),
            user.getId(),
            user.getDisplayName(),
            user.getEmail(),
            role.getId(),
            role.getName(),
            membership.getStatus().name(),
            membership.getJoinedAt()
        );
    }

    private OrganizationInvitationResponse toInvitationResponse(OrganizationInvitation invitation) {
        var role = roleRepository.findById(invitation.getRoleId())
            .orElseThrow(() -> new IllegalArgumentException("Role not found: " + invitation.getRoleId()));

        return new OrganizationInvitationResponse(
            invitation.getId(),
            invitation.getOrganizationId(),
            invitation.getInvitedEmail(),
            role.getId(),
            role.getName(),
            invitation.getStatus().name(),
            invitation.getExpiresAt(),
            invitation.getCreatedAt()
        );
    }

    private OrganizationRoleResponse toRoleResponse(Role role) {
        return new OrganizationRoleResponse(
            role.getId(),
            role.getName(),
            role.getCode(),
            role.getDescription()
        );
    }
}