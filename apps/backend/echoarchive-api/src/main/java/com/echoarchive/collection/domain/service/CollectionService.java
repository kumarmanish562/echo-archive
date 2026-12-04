package com.echoarchive.collection.domain.service;

import com.echoarchive.collection.domain.model.Collection;
import com.echoarchive.collection.domain.repository.AccessControlRepository;
import com.echoarchive.collection.domain.repository.CollectionRepository;
import com.echoarchive.collection.domain.repository.CollectionStatisticsRepository;
import com.echoarchive.collection.domain.exception.CollectionNotFoundException;
import com.echoarchive.collection.domain.exception.DuplicateCollectionSlugException;
import com.echoarchive.collection.domain.model.CollectionStatistics;
import com.echoarchive.audit.domain.model.AuditLog;
import com.echoarchive.audit.domain.repository.AuditLogRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for collection management
 */
@Service
@Transactional
public class CollectionService {
    
    private final CollectionRepository collectionRepository;
    private final AccessControlRepository accessControlRepository;
    private final CollectionStatisticsRepository collectionStatisticsRepository;
    private final AuditLogRepository auditLogRepository;
    
    public CollectionService(
        CollectionRepository collectionRepository,
        AccessControlRepository accessControlRepository,
        CollectionStatisticsRepository collectionStatisticsRepository,
        AuditLogRepository auditLogRepository
    ) {
        this.collectionRepository = collectionRepository;
        this.accessControlRepository = accessControlRepository;
        this.collectionStatisticsRepository = collectionStatisticsRepository;
        this.auditLogRepository = auditLogRepository;
    }
    
    public Collection createCollection(UUID userId, Collection collection) {
        // Validate organization access
        if (!accessControlRepository.canUserCreateCollection(userId, collection.getOrganizationId())) {
            throw new AccessDeniedException("User does not have permission to create collection in this organization");
        }
        
        // Check for duplicate slug
        if (collectionRepository.findByOrganizationIdAndSlug(collection.getOrganizationId(), collection.getSlug()).isPresent()) {
            throw new DuplicateCollectionSlugException(collection.getSlug(), collection.getOrganizationId().toString());
        }
        
        // Set timestamps
        collection = Collection.builder()
            .id(collection.getId())
            .organizationId(collection.getOrganizationId())
            .name(collection.getName())
            .slug(collection.getSlug())
            .description(collection.getDescription())
            .coverAssetId(collection.getCoverAssetId())
            .visibility(collection.getVisibility())
            .status(Collection.Status.DRAFT)
            .createdById(userId)
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();
        
        var savedCollection = collectionRepository.save(collection);
        
        // Log audit event
        logAuditEvent(AuditAction.COLLECTION_CREATED, savedCollection, userId);
        
        return savedCollection;
    }
    
    public Collection getCollection(UUID collectionId) {
        var collection = collectionRepository.findById(collectionId)
            .orElseThrow(() -> new CollectionNotFoundException(collectionId));
        return collection;
    }
    
    public Collection updateCollection(UUID collectionId, UUID userId, Collection collection) {
        var existing = collectionRepository.findById(collectionId)
            .orElseThrow(() -> new CollectionNotFoundException(collectionId));
        
        // Validate access
        if (!accessControlRepository.canUserUpdateCollection(userId, collectionId)) {
            throw new AccessDeniedException("User does not have permission to update this collection");
        }
        
        // Validate organization cannot be changed
        if (!existing.getOrganizationId().equals(collection.getOrganizationId())) {
            throw new IllegalArgumentException("Cannot change collection organization");
        }
        
        // Check for duplicate slug
        if (!existing.getSlug().equals(collection.getSlug()) &&
            collectionRepository.findByOrganizationIdAndSlug(collection.getOrganizationId(), collection.getSlug()).isPresent()) {
            throw new DuplicateCollectionSlugException(collection.getSlug(), collection.getOrganizationId().toString());
        }
        
        var updatedCollection = Collection.builder()
            .id(existing.getId())
            .organizationId(existing.getOrganizationId())
            .name(collection.getName() != null ? collection.getName() : existing.getName())
            .slug(collection.getSlug() != null ? collection.getSlug() : existing.getSlug())
            .description(collection.getDescription() != null ? collection.getDescription() : existing.getDescription())
            .coverAssetId(collection.getCoverAssetId() != null ? collection.getCoverAssetId() : existing.getCoverAssetId())
            .visibility(collection.getVisibility() != null ? collection.getVisibility() : existing.getVisibility())
            .status(existing.getStatus())
            .createdById(existing.getCreatedById())
            .updatedById(userId)
            .createdAt(existing.getCreatedAt())
            .updatedAt(Instant.now())
            .build();
        
        var savedCollection = collectionRepository.save(updatedCollection);
        
        // Log audit event
        logAuditEvent(AuditAction.COLLECTION_UPDATED, savedCollection, userId);
        
        return savedCollection;
    }
    
    public List<Collection> listAccessibleCollections(UUID userId) {
        var accessibleCollectionIds = accessControlRepository.getAccessibleCollectionIds(userId);
        return accessibleCollectionIds.stream()
            .map(collectionRepository::findById)
            .filter(Optional::isPresent)
            .map(Optional::get)
            .toList();
    }
    
    public List<Collection> listCollectionsByOrganization(UUID userId, UUID organizationId) {
        // Validate access to organization
        if (!accessControlRepository.canUserViewCollection(userId, organizationId)) {
            throw new AccessDeniedException("User does not have access to this organization");
        }
        return collectionRepository.findByOrganizationId(organizationId);
    }
    
    public Collection archiveCollection(UUID collectionId, UUID userId) {
        var collection = collectionRepository.findById(collectionId)
            .orElseThrow(() -> new CollectionNotFoundException(collectionId));
        
        if (!accessControlRepository.canUserArchiveCollection(userId, collectionId)) {
            throw new AccessDeniedException("User does not have permission to archive this collection");
        }
        
        var archivedCollection = Collection.builder()
            .id(collection.getId())
            .organizationId(collection.getOrganizationId())
            .name(collection.getName())
            .slug(collection.getSlug())
            .description(collection.getDescription())
            .coverAssetId(collection.getCoverAssetId())
            .visibility(collection.getVisibility())
            .status(Collection.Status.ARCHIVED)
            .createdById(collection.getCreatedById())
            .updatedById(userId)
            .createdAt(collection.getCreatedAt())
            .updatedAt(Instant.now())
            .build();
        
        var savedCollection = collectionRepository.save(archivedCollection);
        
        // Log audit event
        logAuditEvent(AuditAction.COLLECTION_ARCHIVED, savedCollection, userId);
        
        return savedCollection;
    }
    
    public Collection restoreCollection(UUID collectionId, UUID userId) {
        var collection = collectionRepository.findById(collectionId)
            .orElseThrow(() -> new CollectionNotFoundException(collectionId));
        
        if (!accessControlRepository.canUserArchiveCollection(userId, collectionId)) {
            throw new AccessDeniedException("User does not have permission to restore this collection");
        }
        
        var restoredCollection = Collection.builder()
            .id(collection.getId())
            .organizationId(collection.getOrganizationId())
            .name(collection.getName())
            .slug(collection.getSlug())
            .description(collection.getDescription())
            .coverAssetId(collection.getCoverAssetId())
            .visibility(collection.getVisibility())
            .status(Collection.Status.ACTIVE)
            .createdById(collection.getCreatedById())
            .updatedById(userId)
            .createdAt(collection.getCreatedAt())
            .updatedAt(Instant.now())
            .build();
        
        var savedCollection = collectionRepository.save(restoredCollection);
        
        // Log audit event
        logAuditEvent(AuditAction.COLLECTION_RESTORED, savedCollection, userId);
        
        return savedCollection;
    }
    
    public CollectionStatistics getCollectionStatistics(UUID collectionId) {
        return collectionStatisticsRepository.getStatistics(collectionId)
            .orElseThrow(() -> new CollectionNotFoundException(collectionId));
    }
    
    private void logAuditEvent(AuditAction action, Collection collection, UUID userId) {
        var auditLog = AuditLog.builder()
            .actorUserId(userId)
            .organizationId(collection.getOrganizationId())
            .action(action.name())
            .resourceType("COLLECTION")
            .resourceId(collection.getId())
            .createdAt(Instant.now())
            .build();
        
        auditLogRepository.save(auditLog);
    }
    
    public enum AuditAction {
        COLLECTION_CREATED,
        COLLECTION_UPDATED,
        COLLECTION_ARCHIVED,
        COLLECTION_RESTORED
    }
}