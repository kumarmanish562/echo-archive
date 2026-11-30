package com.echoarchive.organization.domain.repository;

import com.echoarchive.organization.domain.model.OrganizationInvitation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for organization invitation management
 */
public interface OrganizationInvitationRepository {
    
    Optional<OrganizationInvitation> findById(UUID id);
    
    Optional<OrganizationInvitation> findByTokenHash(String tokenHash);
    
    List<OrganizationInvitation> findByOrganizationId(UUID organizationId);
    
    List<OrganizationInvitation> findByInvitedEmail(String email);
    
    List<OrganizationInvitation> findByStatusAndExpiresBefore(OrganizationInvitation.Status status, java.time.Instant instant);
    
    OrganizationInvitation save(OrganizationInvitation invitation);
    
    void delete(OrganizationInvitation invitation);
}