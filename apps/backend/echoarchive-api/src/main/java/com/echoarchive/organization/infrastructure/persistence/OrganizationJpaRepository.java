package com.echoarchive.organization.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for organizations
 */
@Repository
public interface OrganizationJpaRepository extends JpaRepository<OrganizationEntity, UUID> {
    
    Optional<OrganizationEntity> findBySlug(String slug);
    
    List<OrganizationEntity> findByCreatedById(UUID userId);
}