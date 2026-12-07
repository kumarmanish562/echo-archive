package com.echoarchive.organization;

import com.echoarchive.identity.api.dto.AuthContextResponse;
import com.echoarchive.identity.domain.model.UserProfile;
import com.echoarchive.identity.domain.repository.UserProfileRepository;
import com.echoarchive.organization.api.dto.*;
import com.echoarchive.organization.application.OrganizationService;
import com.echoarchive.organization.domain.model.*;
import com.echoarchive.organization.domain.repository.*;
import com.echoarchive.authorization.domain.model.Role;
import com.echoarchive.authorization.domain.repository.RoleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OrganizationServiceTest {

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private OrganizationMembershipRepository membershipRepository;

    @Mock
    private OrganizationInvitationRepository invitationRepository;

    @Mock
    private UserProfileRepository userProfileRepository;

    @Mock
    private RoleRepository roleRepository;

    @InjectMocks
    private OrganizationService organizationService;

    private UUID userId;
    private UUID organizationId;
    private UserProfile userProfile;
    private Organization organization;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        userId = UUID.randomUUID();
        organizationId = UUID.randomUUID();
        userProfile = UserProfile.builder()
            .id(userId)
            .displayName("Test User")
            .email("test@example.com")
            .build();
        organization = Organization.builder()
            .id(organizationId)
            .name("Test Organization")
            .slug("test-organization")
            .createdById(userId)
            .build();
    }

    @Test
    void createOrganization_createsOrganizationAndMembership() {
        // Given
        var request = new CreateOrganizationRequest("New Org", "Description");
        var ownerRole = Role.builder().id(UUID.randomUUID()).code("OWNER").build();

        when(userProfileRepository.findById(userId)).thenReturn(Optional.of(userProfile));
        when(organizationRepository.save(any(Organization.class))).thenAnswer(inv -> {
            Organization arg = inv.getArgument(0);
            return Organization.builder()
                .id(organizationId)
                .name(arg.getName())
                .slug(arg.getSlug())
                .description(arg.getDescription())
                .status(arg.getStatus())
                .createdById(arg.getCreatedById())
                .build();
        });
        when(roleRepository.findByCode("OWNER")).thenReturn(Optional.of(ownerRole));

        // When
        OrganizationResponse response = organizationService.createOrganization(userId, request);

        // Then
        assertNotNull(response);
        assertEquals("New Org", response.name());
        verify(organizationRepository, times(1)).save(any(Organization.class));
        verify(membershipRepository, times(1)).save(any(OrganizationMembership.class));
    }

    @Test
    void listUserOrganizations_returnsOrganizations() {
        // Given
        when(organizationRepository.findByUserId(userId)).thenReturn(List.of(organization));

        // When
        OrganizationResponse[] responses = organizationService.listUserOrganizations(userId);

        // Then
        assertNotNull(responses);
        assertEquals(1, responses.length);
        assertEquals("Test Organization", responses[0].name());
    }

    @Test
    void getOrganization_returnsOrganization() {
        // Given
        when(organizationRepository.findById(organizationId)).thenReturn(Optional.of(organization));

        // When
        OrganizationResponse response = organizationService.getOrganization(organizationId);

        // Then
        assertNotNull(response);
        assertEquals("Test Organization", response.name());
    }

    @Test
    void inviteMember_createsInvitation() {
        // Given
        var request = new InviteMemberRequest("member@example.com", "RESEARCHER");
        var ownerRoleId = UUID.randomUUID();
        var ownerRole = Role.builder().id(ownerRoleId).name("Owner").code("OWNER").build();
        var role = Role.builder().id(UUID.randomUUID()).name("Researcher").code("RESEARCHER").build();
        var membership = OrganizationMembership.builder()
            .id(UUID.randomUUID())
            .organizationId(organizationId)
            .userId(userId)
            .roleId(ownerRoleId)
            .build();

        when(organizationRepository.findById(organizationId)).thenReturn(Optional.of(organization));
        when(membershipRepository.findByOrganizationIdAndUserId(organizationId, userId))
            .thenReturn(Optional.of(membership));
        when(roleRepository.findById(ownerRoleId)).thenReturn(Optional.of(ownerRole));
        when(roleRepository.findByCode("RESEARCHER")).thenReturn(Optional.of(role));
        when(roleRepository.findById(role.getId())).thenReturn(Optional.of(role));
        when(invitationRepository.save(any(OrganizationInvitation.class)))
            .thenAnswer(inv -> inv.getArgument(0));

        // When
        OrganizationInvitationResponse response = organizationService.inviteMember(
            organizationId, userId, request
        );

        // Then
        assertNotNull(response);
        assertEquals("member@example.com", response.invitedEmail());
        verify(invitationRepository, times(1)).save(any(OrganizationInvitation.class));
    }

    @Test
    void updateMemberRole_updatesMembership() {
        // Given
        var request = new UpdateMemberRoleRequest("ARCHIVE_MANAGER");
        var ownerRoleId = UUID.randomUUID();
        var ownerRole = Role.builder().id(ownerRoleId).name("Owner").code("OWNER").build();
        var role = Role.builder().id(UUID.randomUUID()).name("Archive Manager").code("ARCHIVE_MANAGER").build();
        var membership = OrganizationMembership.builder()
            .id(UUID.randomUUID())
            .organizationId(organizationId)
            .userId(userId)
            .roleId(ownerRoleId)
            .build();

        when(organizationRepository.findById(organizationId)).thenReturn(Optional.of(organization));
        when(membershipRepository.findByOrganizationIdAndUserId(organizationId, userId))
            .thenReturn(Optional.of(membership));
        when(membershipRepository.findById(membership.getId())).thenReturn(Optional.of(membership));
        when(roleRepository.findById(ownerRoleId)).thenReturn(Optional.of(ownerRole));
        when(roleRepository.findByCode("ARCHIVE_MANAGER")).thenReturn(Optional.of(role));
        when(membershipRepository.save(any(OrganizationMembership.class)))
            .thenAnswer(inv -> inv.getArgument(0));

        // When
        organizationService.updateMemberRole(organizationId, membership.getId(), userId, request);

        // Then
        verify(membershipRepository, times(1)).save(any(OrganizationMembership.class));
    }
}