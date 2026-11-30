package com.echoarchive.organization.domain.repository;

import com.echoarchive.organization.domain.model.OrganizationMembership;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for organization membership management
 */
public interface OrganizationMembershipRepository {
    
    Optional<OrganizationMembership> findById(UUID id);
    
    Optional<OrganizationMembership> findByOrganizationIdAndUserId(UUID organizationId, UUID userId);
    
    List<OrganizationMembership> findByOrganizationId(UUID organizationId);
    
    List<OrganizationMembership> findByUserId(UUID userId);
    
    List<OrganizationMembership> findByOrganizationIdAndStatus(UUID organizationId, OrganizationMembership.Status status);
    
    OrganizationMembership save(OrganizationMembership membership);
    
    void delete(OrganizationMembership membership);
}