package com.echoarchive.collection.domain.service;

import com.echoarchive.collection.domain.repository.AccessControlRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Service for access control decisions
 */
@Service
@Transactional
public class AccessControlService {
    
    private final AccessControlRepository accessControlRepository;
    
    public AccessControlService(AccessControlRepository accessControlRepository) {
        this.accessControlRepository = accessControlRepository;
    }
    
    public boolean canUserCreateCollection(UUID userId, UUID organizationId) {
        return accessControlRepository.canUserCreateCollection(userId, organizationId);
    }
    
    public boolean canUserViewCollection(UUID userId, UUID collectionId) {
        return accessControlRepository.canUserViewCollection(userId, collectionId);
    }
    
    public boolean canUserUpdateCollection(UUID userId, UUID collectionId) {
        return accessControlRepository.canUserUpdateCollection(userId, collectionId);
    }
    
    public boolean canUserArchiveCollection(UUID userId, UUID collectionId) {
        return accessControlRepository.canUserArchiveCollection(userId, collectionId);
    }
    
    public List<UUID> getAccessibleCollectionIds(UUID userId) {
        return accessControlRepository.getAccessibleCollectionIds(userId);
    }
}