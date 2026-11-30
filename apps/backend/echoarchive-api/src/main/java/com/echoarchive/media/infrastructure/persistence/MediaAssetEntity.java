package com.echoarchive.media.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for media asset
 */
@Entity
@Table(name = "media_assets", indexes = {
    @Index(name = "idx_media_organization", columnList = "organization_id"),
    @Index(name = "idx_media_archive_record", columnList = "archive_record_id"),
    @Index(name = "idx_media_uploaded_by", columnList = "uploaded_by_id"),
    @Index(name = "idx_media_status", columnList = "status"),
    @Index(name = "idx_media_object_key", columnList = "object_key")
})
public class MediaAssetEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "archive_record_id")
    private UUID archiveRecordId;
    
    @Column(name = "uploaded_by_id", nullable = false)
    private UUID uploadedById;
    
    @Column(name = "original_filename", nullable = false)
    private String originalFilename;
    
    @Column(name = "object_key", nullable = false, unique = true)
    private String objectKey;
    
    @Column(name = "bucket_name", nullable = false)
    private String bucketName;
    
    @Column(name = "media_type", nullable = false)
    @Enumerated(EnumType.STRING)
    private MediaType mediaType;
    
    @Column(name = "detected_mime_type")
    private String detectedMimeType;
    
    @Column(name = "file_extension")
    private String fileExtension;
    
    @Column(name = "file_size_bytes", nullable = false)
    private long fileSizeBytes;
    
    @Column(name = "checksum_sha256")
    private String checksumSha256;
    
    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private MediaStatus status;
    
    @Column(name = "visibility", nullable = false)
    @Enumerated(EnumType.STRING)
    private Visibility visibility;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    @Column(name = "verified_at")
    private Instant verifiedAt;
    
    @Column(name = "updated_at")
    private Instant updatedAt;
    
    // Constructors
    public MediaAssetEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getArchiveRecordId() { return archiveRecordId; }
    public void setArchiveRecordId(UUID archiveRecordId) { this.archiveRecordId = archiveRecordId; }
    
    public UUID getUploadedById() { return uploadedById; }
    public void setUploadedById(UUID uploadedById) { this.uploadedById = uploadedById; }
    
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
    
    public String getObjectKey() { return objectKey; }
    public void setObjectKey(String objectKey) { this.objectKey = objectKey; }
    
    public String getBucketName() { return bucketName; }
    public void setBucketName(String bucketName) { this.bucketName = bucketName; }
    
    public MediaType getMediaType() { return mediaType; }
    public void setMediaType(MediaType mediaType) { this.mediaType = mediaType; }
    
    public String getDetectedMimeType() { return detectedMimeType; }
    public void setDetectedMimeType(String detectedMimeType) { this.detectedMimeType = detectedMimeType; }
    
    public String getFileExtension() { return fileExtension; }
    public void setFileExtension(String fileExtension) { this.fileExtension = fileExtension; }
    
    public long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }
    
    public String getChecksumSha256() { return checksumSha256; }
    public void setChecksumSha256(String checksumSha256) { this.checksumSha256 = checksumSha256; }
    
    public MediaStatus getStatus() { return status; }
    public void setStatus(MediaStatus status) { this.status = status; }
    
    public Visibility getVisibility() { return visibility; }
    public void setVisibility(Visibility visibility) { this.visibility = visibility; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    
    public Instant getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(Instant verifiedAt) { this.verifiedAt = verifiedAt; }
    
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    
    // Enums
    public enum MediaType {
        IMAGE, VIDEO, AUDIO, DOCUMENT, MODEL_3D
    }
    
    public enum MediaStatus {
        INITIATED, UPLOADED, PROCESSING, VERIFIED, DEGRADED, DELETED
    }
    
    public enum Visibility {
        PUBLIC, ORGANIZATION, RESTRICTED
    }
}
