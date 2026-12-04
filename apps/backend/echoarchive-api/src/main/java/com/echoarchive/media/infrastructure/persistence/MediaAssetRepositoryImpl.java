package com.echoarchive.media.infrastructure.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.*;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.echoarchive.media.domain.repository.MediaAssetRepository;
import com.echoarchive.media.domain.model.MediaAsset;
import com.echoarchive.media.domain.model.MediaStatus;
import com.echoarchive.media.domain.model.MediaType;
import org.springframework.stereotype.Repository;

/**
 * JPA repository implementation for media assets
 */
@Repository
public class MediaAssetRepositoryImpl implements MediaAssetRepository {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Override
    public Optional<MediaAsset> findById(UUID id) {
        MediaAssetEntity entity = entityManager.find(MediaAssetEntity.class, id);
        return Optional.ofNullable(entity).map(this::toDomain);
    }
    
    @Override
    public Optional<MediaAsset> findByObjectKey(String objectKey) {
        TypedQuery<MediaAssetEntity> query = entityManager.createQuery(
            "SELECT e FROM MediaAssetEntity e WHERE e.objectKey = :objectKey", MediaAssetEntity.class);
        query.setParameter("objectKey", objectKey);
        return Optional.ofNullable(query.getSingleResult()).map(this::toDomain);
    }
    
    @Override
    public List<MediaAsset> findByOrganizationId(UUID organizationId) {
        TypedQuery<MediaAssetEntity> query = entityManager.createQuery(
            "SELECT e FROM MediaAssetEntity e WHERE e.organizationId = :organizationId", MediaAssetEntity.class);
        query.setParameter("organizationId", organizationId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<MediaAsset> findByArchiveRecordId(UUID archiveRecordId) {
        TypedQuery<MediaAssetEntity> query = entityManager.createQuery(
            "SELECT e FROM MediaAssetEntity e WHERE e.archiveRecordId = :archiveRecordId", MediaAssetEntity.class);
        query.setParameter("archiveRecordId", archiveRecordId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<MediaAsset> findByUploadedById(UUID userId) {
        TypedQuery<MediaAssetEntity> query = entityManager.createQuery(
            "SELECT e FROM MediaAssetEntity e WHERE e.uploadedById = :userId", MediaAssetEntity.class);
        query.setParameter("userId", userId);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<MediaAsset> findByStatus(MediaStatus status) {
        TypedQuery<MediaAssetEntity> query = entityManager.createQuery(
            "SELECT e FROM MediaAssetEntity e WHERE e.status = :status", MediaAssetEntity.class);
        query.setParameter("status", MediaAssetEntity.MediaStatus.valueOf(status.name()));
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public List<MediaAsset> findAvailableAssetsForRecord(UUID recordId) {
        TypedQuery<MediaAssetEntity> query = entityManager.createQuery(
            "SELECT e FROM MediaAssetEntity e WHERE e.archiveRecordId = :recordId AND e.status = :status", 
            MediaAssetEntity.class);
        query.setParameter("recordId", recordId);
        query.setParameter("status", MediaAssetEntity.MediaStatus.VERIFIED);
        return query.getResultList().stream().map(this::toDomain).toList();
    }
    
    @Override
    public MediaAsset save(MediaAsset asset) {
        MediaAssetEntity entity = toEntity(asset);
        entityManager.persist(entity);
        return toDomain(entity);
    }
    
    @Override
    public void delete(MediaAsset asset) {
        MediaAssetEntity entity = entityManager.find(MediaAssetEntity.class, asset.getId());
        if (entity != null) {
            entityManager.remove(entity);
        }
    }
    
    private MediaAsset toDomain(MediaAssetEntity entity) {
        return MediaAsset.builder()
            .id(entity.getId())
            .organizationId(entity.getOrganizationId())
            .archiveRecordId(entity.getArchiveRecordId())
            .uploadedById(entity.getUploadedById())
            .originalFilename(entity.getOriginalFilename())
            .objectKey(entity.getObjectKey())
            .bucketName(entity.getBucketName())
            .mediaType(MediaType.valueOf(entity.getMediaType().name()))
            .detectedMimeType(entity.getDetectedMimeType())
            .fileExtension(entity.getFileExtension())
            .fileSizeBytes(entity.getFileSizeBytes())
            .checksumSha256(entity.getChecksumSha256())
            .status(MediaStatus.valueOf(entity.getStatus().name()))
            .visibility(MediaAsset.Visibility.valueOf(entity.getVisibility().name()))
            .createdAt(entity.getCreatedAt())
            .verifiedAt(entity.getVerifiedAt())
            .updatedAt(entity.getUpdatedAt())
            .build();
    }
    
    private MediaAssetEntity toEntity(MediaAsset asset) {
        MediaAssetEntity entity = new MediaAssetEntity();
        entity.setId(asset.getId());
        entity.setOrganizationId(asset.getOrganizationId());
        entity.setArchiveRecordId(asset.getArchiveRecordId());
        entity.setUploadedById(asset.getUploadedById());
        entity.setOriginalFilename(asset.getOriginalFilename());
        entity.setObjectKey(asset.getObjectKey());
        entity.setBucketName(asset.getBucketName());
        entity.setMediaType(MediaAssetEntity.MediaType.valueOf(asset.getMediaType().name()));
        entity.setDetectedMimeType(asset.getDetectedMimeType());
        entity.setFileExtension(asset.getFileExtension());
        entity.setFileSizeBytes(asset.getFileSizeBytes());
        entity.setChecksumSha256(asset.getChecksumSha256());
        entity.setStatus(MediaAssetEntity.MediaStatus.valueOf(asset.getStatus().name()));
        entity.setVisibility(MediaAssetEntity.Visibility.valueOf(asset.getVisibility().name()));
        entity.setCreatedAt(asset.getCreatedAt());
        entity.setVerifiedAt(asset.getVerifiedAt());
        entity.setUpdatedAt(asset.getUpdatedAt());
        return entity;
    }
}
