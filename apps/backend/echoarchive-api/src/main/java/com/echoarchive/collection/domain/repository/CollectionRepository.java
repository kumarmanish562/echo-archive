package com.echoarchive.collection.domain.repository;

import com.echoarchive.collection.domain.model.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for collection management
 */
public interface CollectionRepository {
    
    Optional<Collection> findById(UUID id);
    
    Optional<Collection> findByOrganizationIdAndSlug(UUID organizationId, String slug);
    
    List<Collection> findByOrganizationId(UUID organizationId);
    
    List<Collection> findByStatus(Collection.Status status);
    
    List<Collection> findByOrganizationIdAndStatus(UUID organizationId, Collection.Status status);
    
    Collection save(Collection collection);
    
    void delete(Collection collection);
}