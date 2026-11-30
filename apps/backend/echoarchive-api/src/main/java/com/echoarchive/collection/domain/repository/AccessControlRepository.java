package com.echoarchive.collection.domain.repository;

import java.util.List;
import java.util.UUID;

/**
 * Repository interface for access control decisions
 */
public interface AccessControlRepository {
    
    boolean canUserCreateCollection(UUID userId, UUID organizationId);
    
    boolean canUserViewCollection(UUID userId, UUID collectionId);
    
    boolean canUserUpdateCollection(UUID userId, UUID collectionId);
    
    boolean canUserArchiveCollection(UUID userId, UUID collectionId);
    
    List<UUID> getAccessibleCollectionIds(UUID userId);
}