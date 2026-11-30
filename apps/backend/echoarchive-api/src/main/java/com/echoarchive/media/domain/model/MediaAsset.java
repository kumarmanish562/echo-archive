package com.echoarchive.media.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Media asset domain model for uploaded objects
 */
public class MediaAsset {
    private final UUID id;
    private final UUID organizationId;
    private final UUID archiveRecordId;
    private final UUID uploadedById;
    private final String originalFilename;
    private final String objectKey;
    private final String bucketName;
    private final MediaType mediaType;
    private final String detectedMimeType;
    private final String fileExtension;
    private final long fileSizeBytes;
    private final String checksumSha256;
    private final MediaStatus status;
    private final Visibility visibility;
    private final Instant createdAt;
    private final Instant verifiedAt;
    private final Instant updatedAt;

    public enum Visibility {
        PUBLIC,
        ORGANIZATION,
        RESTRICTED
    }

    private MediaAsset(Builder builder) {
        this.id = builder.id;
        this.organizationId = builder.organizationId;
        this.archiveRecordId = builder.archiveRecordId;
        this.uploadedById = builder.uploadedById;
        this.originalFilename = builder.originalFilename;
        this.objectKey = builder.objectKey;
        this.bucketName = builder.bucketName;
        this.mediaType = builder.mediaType;
        this.detectedMimeType = builder.detectedMimeType;
        this.fileExtension = builder.fileExtension;
        this.fileSizeBytes = builder.fileSizeBytes;
        this.checksumSha256 = builder.checksumSha256;
        this.status = builder.status;
        this.visibility = builder.visibility;
        this.createdAt = builder.createdAt;
        this.verifiedAt = builder.verifiedAt;
        this.updatedAt = builder.updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrganizationId() {
        return organizationId;
    }

    public UUID getArchiveRecordId() {
        return archiveRecordId;
    }

    public UUID getUploadedById() {
        return uploadedById;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public String getBucketName() {
        return bucketName;
    }

    public MediaType getMediaType() {
        return mediaType;
    }

    public String getDetectedMimeType() {
        return detectedMimeType;
    }

    public String getFileExtension() {
        return fileExtension;
    }

    public long getFileSizeBytes() {
        return fileSizeBytes;
    }

    public String getChecksumSha256() {
        return checksumSha256;
    }

    public MediaStatus getStatus() {
        return status;
    }

    public Visibility getVisibility() {
        return visibility;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public boolean isAvailable() {
        return status == MediaStatus.VERIFIED;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID organizationId;
        private UUID archiveRecordId;
        private UUID uploadedById;
        private String originalFilename;
        private String objectKey;
        private String bucketName;
        private MediaType mediaType;
        private String detectedMimeType;
        private String fileExtension;
        private long fileSizeBytes;
        private String checksumSha256;
        private MediaStatus status = MediaStatus.INITIATED;
        private Visibility visibility = Visibility.ORGANIZATION;
        private Instant createdAt;
        private Instant verifiedAt;
        private Instant updatedAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder organizationId(UUID organizationId) {
            this.organizationId = organizationId;
            return this;
        }

        public Builder archiveRecordId(UUID archiveRecordId) {
            this.archiveRecordId = archiveRecordId;
            return this;
        }

        public Builder uploadedById(UUID uploadedById) {
            this.uploadedById = uploadedById;
            return this;
        }

        public Builder originalFilename(String originalFilename) {
            this.originalFilename = originalFilename;
            return this;
        }

        public Builder objectKey(String objectKey) {
            this.objectKey = objectKey;
            return this;
        }

        public Builder bucketName(String bucketName) {
            this.bucketName = bucketName;
            return this;
        }

        public Builder mediaType(MediaType mediaType) {
            this.mediaType = mediaType;
            return this;
        }

        public Builder detectedMimeType(String detectedMimeType) {
            this.detectedMimeType = detectedMimeType;
            return this;
        }

        public Builder fileExtension(String fileExtension) {
            this.fileExtension = fileExtension;
            return this;
        }

        public Builder fileSizeBytes(long fileSizeBytes) {
            this.fileSizeBytes = fileSizeBytes;
            return this;
        }

        public Builder checksumSha256(String checksumSha256) {
            this.checksumSha256 = checksumSha256;
            return this;
        }

        public Builder status(MediaStatus status) {
            this.status = status;
            return this;
        }

        public Builder visibility(Visibility visibility) {
            this.visibility = visibility;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder verifiedAt(Instant verifiedAt) {
            this.verifiedAt = verifiedAt;
            return this;
        }

        public Builder updatedAt(Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public MediaAsset build() {
            return new MediaAsset(this);
        }
    }
}
