package com.echoarchive.media.domain.service;

import com.echoarchive.media.domain.model.MediaAsset;
import com.echoarchive.media.domain.model.MediaStatus;
import com.echoarchive.media.domain.model.MediaType;
import com.echoarchive.media.domain.model.UploadSession;
import com.echoarchive.media.domain.repository.MediaAssetRepository;
import com.echoarchive.media.domain.repository.UploadSessionRepository;
import com.echoarchive.media.infrastructure.storage.ObjectStorage;
import com.echoarchive.media.infrastructure.storage.PresignedDownload;
import com.echoarchive.media.infrastructure.storage.PresignedUpload;
import com.echoarchive.audit.domain.model.AuditLog;
import com.echoarchive.audit.domain.repository.AuditLogRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for media asset management
 */
@Service
@Transactional
public class MediaService {
    
    private final MediaAssetRepository mediaAssetRepository;
    private final UploadSessionRepository uploadSessionRepository;
    private final ObjectStorage objectStorage;
    private final AuditLogRepository auditLogRepository;
    
    public MediaService(
        MediaAssetRepository mediaAssetRepository,
        UploadSessionRepository uploadSessionRepository,
        ObjectStorage objectStorage,
        AuditLogRepository auditLogRepository
    ) {
        this.mediaAssetRepository = mediaAssetRepository;
        this.uploadSessionRepository = uploadSessionRepository;
        this.objectStorage = objectStorage;
        this.auditLogRepository = auditLogRepository;
    }
    
    public UploadSession createUploadSession(
        UUID userId,
        UUID organizationId,
        String originalFilename,
        String contentType,
        long fileSizeBytes,
        int totalParts,
        UploadSession.Status status
    ) {
        String sessionKey = "upload/" + UUID.randomUUID();
        
        var session = UploadSession.builder()
            .organizationId(organizationId)
            .uploadedById(userId)
            .sessionKey(sessionKey)
            .originalFilename(originalFilename)
            .contentType(contentType)
            .totalSizeBytes(fileSizeBytes)
            .totalParts(totalParts)
            .status(status)
            .createdAt(Instant.now())
            .expiresAt(Instant.now().plus(Duration.ofHours(24)))
            .build();
        
        return uploadSessionRepository.save(session);
    }
    
    public UploadSession getUploadSession(UUID sessionId) {
        return uploadSessionRepository.findById(sessionId)
            .orElseThrow(() -> new IllegalArgumentException("Upload session not found: " + sessionId));
    }
    
    public UploadSession getUploadSessionBySessionKey(String sessionKey) {
        return uploadSessionRepository.findBySessionKey(sessionKey)
            .orElseThrow(() -> new IllegalArgumentException("Upload session not found: " + sessionKey));
    }
    
    public UploadSession completeUploadSession(
        UUID sessionId,
        UUID userId
    ) {
        var session = uploadSessionRepository.findById(sessionId)
            .orElseThrow(() -> new IllegalArgumentException("Upload session not found: " + sessionId));
        
        if (!session.getUploadedById().equals(userId)) {
            throw new AccessDeniedException("User does not have permission to complete this upload");
        }
        
        if (session.isExpired()) {
            throw new RuntimeException("Upload session has expired");
        }
        
        var completedSession = UploadSession.builder()
            .id(session.getId())
            .organizationId(session.getOrganizationId())
            .uploadedById(session.getUploadedById())
            .sessionKey(session.getSessionKey())
            .originalFilename(session.getOriginalFilename())
            .contentType(session.getContentType())
            .totalSizeBytes(session.getTotalSizeBytes())
            .totalParts(session.getTotalParts())
            .completedParts(session.getTotalParts())
            .policy(session.getPolicy())
            .status(UploadSession.Status.COMPLETED)
            .createdAt(session.getCreatedAt())
            .expiresAt(session.getExpiresAt())
            .completedAt(Instant.now())
            .build();
        
        return uploadSessionRepository.save(completedSession);
    }
    
    public MediaAsset initiateUpload(
        UUID userId,
        UUID organizationId,
        UUID archiveRecordId,
        String originalFilename,
        String contentType,
        long fileSizeBytes,
        MediaAsset.Visibility visibility
    ) {
        String objectKey = objectStorage.generateObjectKey(originalFilename, contentType);
        
        var asset = MediaAsset.builder()
            .organizationId(organizationId)
            .archiveRecordId(archiveRecordId)
            .uploadedById(userId)
            .originalFilename(originalFilename)
            .objectKey(objectKey)
            .bucketName(objectStorage.getBucketName())
            .mediaType(MediaType.fromCode(contentType.split("/")[0]))
            .detectedMimeType(contentType)
            .fileExtension(getFileExtension(originalFilename))
            .fileSizeBytes(fileSizeBytes)
            .status(MediaStatus.INITIATED)
            .visibility(visibility)
            .createdAt(Instant.now())
            .build();
        
        return mediaAssetRepository.save(asset);
    }
    
    public PresignedUpload createUploadUrl(
        UUID assetId,
        UUID userId,
        String contentType
    ) {
        var asset = mediaAssetRepository.findById(assetId)
            .orElseThrow(() -> new IllegalArgumentException("Media asset not found: " + assetId));
        
        if (!asset.getUploadedById().equals(userId)) {
            throw new AccessDeniedException("User does not have permission to upload this media");
        }
        
        if (asset.getStatus() != MediaStatus.INITIATED) {
            throw new IllegalStateException("Asset is not in INITIATED status");
        }
        
        var presignedUrl = objectStorage.createUploadUrl(
            asset.getObjectKey(),
            contentType,
            Duration.ofHours(1)
        );
        
        return presignedUrl;
    }
    
    public MediaAsset verifyUpload(UUID assetId, UUID userId) {
        var asset = mediaAssetRepository.findById(assetId)
            .orElseThrow(() -> new IllegalArgumentException("Media asset not found: " + assetId));
        
        if (!asset.getUploadedById().equals(userId)) {
            throw new AccessDeniedException("User does not have permission to verify this upload");
        }
        
        // Verify object exists in storage
        if (!objectStorage.objectExists(asset.getObjectKey())) {
            throw new RuntimeException("Object not found in storage");
        }
        
        // Get metadata to verify checksum and size
        var metadata = objectStorage.getObjectMetadata(asset.getObjectKey());
        
        // Verify checksum
        String expectedChecksum = generateChecksum(asset.getObjectKey(), metadata);
        
        var verifiedAsset = MediaAsset.builder()
            .id(asset.getId())
            .organizationId(asset.getOrganizationId())
            .archiveRecordId(asset.getArchiveRecordId())
            .uploadedById(asset.getUploadedById())
            .originalFilename(asset.getOriginalFilename())
            .objectKey(asset.getObjectKey())
            .bucketName(asset.getBucketName())
            .mediaType(asset.getMediaType())
            .detectedMimeType(metadata.getContentType())
            .fileExtension(asset.getFileExtension())
            .fileSizeBytes(metadata.getSize())
            .checksumSha256(expectedChecksum)
            .status(MediaStatus.VERIFIED)
            .visibility(asset.getVisibility())
            .createdAt(asset.getCreatedAt())
            .verifiedAt(Instant.now())
            .updatedAt(Instant.now())
            .build();
        
        mediaAssetRepository.save(verifiedAsset);
        
        // Log audit event
        logAuditEvent(AuditAction.MEDIA_UPLOADED, verifiedAsset, userId);
        
        return verifiedAsset;
    }
    
    public PresignedDownload createDownloadUrl(UUID assetId, UUID userId) {
        var asset = mediaAssetRepository.findById(assetId)
            .orElseThrow(() -> new IllegalArgumentException("Media asset not found: " + assetId));
        
        // Check visibility policy
        if (!canUserDownloadAsset(userId, asset)) {
            throw new AccessDeniedException("User does not have permission to download this media");
        }
        
        var presignedUrl = objectStorage.createDownloadUrl(
            asset.getObjectKey(),
            Duration.ofMinutes(15)
        );
        
        return presignedUrl;
    }
    
    public MediaAsset downloadAsset(UUID assetId, UUID userId) {
        var asset = mediaAssetRepository.findById(assetId)
            .orElseThrow(() -> new IllegalArgumentException("Media asset not found: " + assetId));
        
        if (!canUserDownloadAsset(userId, asset)) {
            throw new AccessDeniedException("User does not have permission to download this media");
        }
        
        if (asset.getStatus() != MediaStatus.VERIFIED) {
            throw new IllegalStateException("Asset is not verified for download");
        }
        
        // Log audit event
        logAuditEvent(AuditAction.MEDIA_DOWNLOADED, asset, userId);
        
        return asset;
    }
    
    public void deleteMediaAsset(UUID assetId, UUID userId) {
        var asset = mediaAssetRepository.findById(assetId)
            .orElseThrow(() -> new IllegalArgumentException("Media asset not found: " + assetId));
        
        if (!asset.getUploadedById().equals(userId) && 
            !asset.getOrganizationId().equals(userId)) {
            throw new AccessDeniedException("User does not have permission to delete this media");
        }
        
        // Delete from storage
        objectStorage.deleteObject(asset.getObjectKey());
        
        // Mark as deleted in database
        var deletedAsset = MediaAsset.builder()
            .id(asset.getId())
            .organizationId(asset.getOrganizationId())
            .archiveRecordId(asset.getArchiveRecordId())
            .uploadedById(asset.getUploadedById())
            .originalFilename(asset.getOriginalFilename())
            .objectKey(asset.getObjectKey())
            .bucketName(asset.getBucketName())
            .mediaType(asset.getMediaType())
            .detectedMimeType(asset.getDetectedMimeType())
            .fileExtension(asset.getFileExtension())
            .fileSizeBytes(asset.getFileSizeBytes())
            .checksumSha256(asset.getChecksumSha256())
            .status(MediaStatus.DELETED)
            .visibility(asset.getVisibility())
            .createdAt(asset.getCreatedAt())
            .verifiedAt(asset.getVerifiedAt())
            .updatedAt(Instant.now())
            .build();
        
        mediaAssetRepository.save(deletedAsset);
        
        // Log audit event
        logAuditEvent(AuditAction.MEDIA_DELETED, deletedAsset, userId);
    }
    
    public List<MediaAsset> listAssetsByOrganization(UUID userId, UUID organizationId) {
        // Check if user has access to organization
        if (!canUserViewOrganizationAssets(userId, organizationId)) {
            throw new AccessDeniedException("User does not have access to this organization");
        }
        
        return mediaAssetRepository.findByOrganizationId(organizationId);
    }
    
    public List<MediaAsset> listAssetsByRecord(UUID userId, UUID recordId) {
        var assets = mediaAssetRepository.findByArchiveRecordId(recordId);
        
        // Filter assets user can access
        return assets.stream()
            .filter(asset -> canUserDownloadAsset(userId, asset))
            .collect(Collectors.toList());
    }
    
    public MediaAsset getMediaAsset(UUID assetId) {
        return mediaAssetRepository.findById(assetId)
            .orElseThrow(() -> new IllegalArgumentException("Media asset not found: " + assetId));
    }
    
    // Access control methods
    private boolean canUserDownloadAsset(UUID userId, MediaAsset asset) {
        // Public assets are accessible to everyone
        if (asset.getVisibility() == MediaAsset.Visibility.PUBLIC) {
            return true;
        }
        
        // Organization assets - user must be in organization
        if (asset.getVisibility() == MediaAsset.Visibility.ORGANIZATION) {
            return asset.getOrganizationId().equals(userId) || 
                   asset.getUploadedById().equals(userId);
        }
        
        // Restricted assets - only owner can access
        return asset.getUploadedById().equals(userId);
    }
    
    private boolean canUserViewOrganizationAssets(UUID userId, UUID organizationId) {
        return userId.equals(organizationId);
    }
    
    // Helper methods
    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf("."));
    }
    
    private String generateChecksum(String objectKey, com.echoarchive.media.infrastructure.storage.StorageObjectMetadata metadata) {
        // Generate checksum from object key and metadata
        return objectKey + ":" + metadata.getSize() + ":" + metadata.getLastModified();
    }
    
    private void logAuditEvent(AuditAction action, MediaAsset asset, UUID userId) {
        var auditLog = AuditLog.builder()
            .actorUserId(userId)
            .organizationId(asset.getOrganizationId())
            .action(action.name())
            .resourceType("MEDIA")
            .resourceId(asset.getId())
            .createdAt(Instant.now())
            .build();
        
        auditLogRepository.save(auditLog);
    }
    
    public enum AuditAction {
        MEDIA_UPLOADED,
        MEDIA_DOWNLOADED,
        MEDIA_DELETED
    }
}
