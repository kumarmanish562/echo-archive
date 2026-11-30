package com.echoarchive.organization.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for organization invitations
 */
@Repository
public interface OrganizationInvitationJpaRepository extends JpaRepository<OrganizationInvitationEntity, UUID> {
    
    Optional<OrganizationInvitationEntity> findByTokenHash(String tokenHash);
    
    List<OrganizationInvitationEntity> findByOrganizationId(UUID organizationId);
    
    List<OrganizationInvitationEntity> findByInvitedEmail(String email);
    
    List<OrganizationInvitationEntity> findByStatusAndExpiresBefore(String status, Instant instant);
}