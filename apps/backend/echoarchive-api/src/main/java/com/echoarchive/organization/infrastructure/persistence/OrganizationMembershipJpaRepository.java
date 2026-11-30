package com.echoarchive.organization.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for organization memberships
 */
@Repository
public interface OrganizationMembershipJpaRepository extends JpaRepository<OrganizationMembershipEntity, UUID> {
    
    Optional<OrganizationMembershipEntity> findByOrganizationIdAndUserId(UUID organizationId, UUID userId);
    
    List<OrganizationMembershipEntity> findByOrganizationId(UUID organizationId);
    
    List<OrganizationMembershipEntity> findByUserId(UUID userId);
    
    List<OrganizationMembershipEntity> findByOrganizationIdAndStatus(UUID organizationId, String status);
}