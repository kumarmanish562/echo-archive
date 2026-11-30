package com.echoarchive.organization.domain.repository;

import com.echoarchive.organization.domain.model.Organization;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for organization management
 */
public interface OrganizationRepository {
    
    Optional<Organization> findById(UUID id);
    
    Optional<Organization> findBySlug(String slug);
    
    List<Organization> findByUserId(UUID userId);
    
    List<Organization> findAll();
    
    Organization save(Organization organization);
    
    void delete(Organization organization);
}