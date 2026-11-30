package com.echoarchive.organization.api;

import com.echoarchive.identity.api.dto.AuthContextResponse;
import com.echoarchive.organization.api.dto.*;
import com.echoarchive.organization.application.OrganizationService;
import com.echoarchive.shared.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Organization API controller
 */
@RestController
@RequestMapping("/api/v1")
public class OrganizationController {

    private final OrganizationService organizationService;

    public OrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    @PostMapping("/organizations")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<OrganizationResponse> createOrganization(
        @CurrentUser UUID userId,
        @RequestBody CreateOrganizationRequest request
    ) {
        var organization = organizationService.createOrganization(userId, request);
        return ResponseEntity.ok(organization);
    }

    @GetMapping("/organizations")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<OrganizationResponse[]> listOrganizations(@CurrentUser UUID userId) {
        var organizations = organizationService.listUserOrganizations(userId);
        return ResponseEntity.ok(organizations);
    }

    @GetMapping("/organizations/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<OrganizationResponse> getOrganization(
        @PathVariable UUID id
    ) {
        var organization = organizationService.getOrganization(id);
        return ResponseEntity.ok(organization);
    }

    @PatchMapping("/organizations/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<OrganizationResponse> updateOrganization(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        @RequestBody UpdateOrganizationRequest request
    ) {
        var organization = organizationService.updateOrganization(id, userId, request);
        return ResponseEntity.ok(organization);
    }

    @GetMapping("/organizations/{id}/members")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<OrganizationMemberResponse[]> listMembers(
        @PathVariable UUID organizationId
    ) {
        var members = organizationService.listMembers(organizationId);
        return ResponseEntity.ok(members);
    }

    @PostMapping("/organizations/{id}/invitations")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<OrganizationInvitationResponse> inviteMember(
        @PathVariable UUID organizationId,
        @CurrentUser UUID userId,
        @RequestBody InviteMemberRequest request
    ) {
        var invitation = organizationService.inviteMember(organizationId, userId, request);
        return ResponseEntity.ok(invitation);
    }

    @GetMapping("/organizations/{id}/invitations")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<OrganizationInvitationResponse[]> listInvitations(
        @PathVariable UUID organizationId
    ) {
        var invitations = organizationService.listInvitations(organizationId);
        return ResponseEntity.ok(invitations);
    }

    @DeleteMapping("/organizations/{id}/invitations/{invitationId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> revokeInvitation(
        @PathVariable UUID organizationId,
        @PathVariable UUID invitationId,
        @CurrentUser UUID userId
    ) {
        organizationService.revokeInvitation(organizationId, invitationId, userId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/invitations/{token}/accept")
    public ResponseEntity<AuthContextResponse.OrganizationContext> acceptInvitation(
        @PathVariable String token
    ) {
        var context = organizationService.acceptInvitation(token);
        return ResponseEntity.ok(context);
    }

    @PatchMapping("/organizations/{id}/members/{memberId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> updateMemberRole(
        @PathVariable UUID organizationId,
        @PathVariable UUID memberId,
        @CurrentUser UUID userId,
        @RequestBody UpdateMemberRoleRequest request
    ) {
        organizationService.updateMemberRole(organizationId, memberId, userId, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/organizations/{id}/members/{memberId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> removeMember(
        @PathVariable UUID organizationId,
        @PathVariable UUID memberId,
        @CurrentUser UUID userId
    ) {
        organizationService.removeMember(organizationId, memberId, userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/organizations/{id}/permissions")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserPermissionsResponse> getMyPermissions(
        @PathVariable UUID organizationId,
        @CurrentUser UUID userId
    ) {
        var permissions = organizationService.getUserPermissions(organizationId, userId);
        return ResponseEntity.ok(permissions);
    }

    @GetMapping("/organizations/{id}/roles")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<OrganizationRoleResponse[]> listRoles(@PathVariable UUID organizationId) {
        var roles = organizationService.listRoles(organizationId);
        return ResponseEntity.ok(roles);
    }

    @GetMapping("/organizations/{id}/members/{memberId}/permissions")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserPermissionsResponse> getMemberPermissions(
        @PathVariable UUID organizationId,
        @PathVariable UUID memberId,
        @CurrentUser UUID userId
    ) {
        var permissions = organizationService.getMemberPermissions(organizationId, memberId, userId);
        return ResponseEntity.ok(permissions);
    }
}