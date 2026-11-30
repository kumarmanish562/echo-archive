package com.echoarchive.media.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Upload session for tracking multipart uploads
 */
public class UploadSession {
    private final UUID id;
    private final UUID organizationId;
    private final UUID uploadedById;
    private final String sessionKey;
    private final String originalFilename;
    private final String contentType;
    private final long totalSizeBytes;
    private final int totalParts;
    private final int completedParts;
    private final MediaPolicy policy;
    private final UploadSession.Status status;
    private final Instant createdAt;
    private final Instant expiresAt;
    private final Instant completedAt;

    public enum Status {
        INITIATED,
        PARTS_UPLOADED,
        COMPLETING,
        COMPLETED,
        ABORTED
    }

    private UploadSession(Builder builder) {
        this.id = builder.id;
        this.organizationId = builder.organizationId;
        this.uploadedById = builder.uploadedById;
        this.sessionKey = builder.sessionKey;
        this.originalFilename = builder.originalFilename;
        this.contentType = builder.contentType;
        this.totalSizeBytes = builder.totalSizeBytes;
        this.totalParts = builder.totalParts;
        this.completedParts = builder.completedParts;
        this.policy = builder.policy;
        this.status = builder.status;
        this.createdAt = builder.createdAt;
        this.expiresAt = builder.expiresAt;
        this.completedAt = builder.completedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrganizationId() {
        return organizationId;
    }

    public UUID getUploadedById() {
        return uploadedById;
    }

    public String getSessionKey() {
        return sessionKey;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public String getContentType() {
        return contentType;
    }

    public long getTotalSizeBytes() {
        return totalSizeBytes;
    }

    public int getTotalParts() {
        return totalParts;
    }

    public int getCompletedParts() {
        return completedParts;
    }

    public MediaPolicy getPolicy() {
        return policy;
    }

    public Status getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public boolean isExpired() {
        return Instant.now().isAfter(expiresAt);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID organizationId;
        private UUID uploadedById;
        private String sessionKey;
        private String originalFilename;
        private String contentType;
        private long totalSizeBytes;
        private int totalParts;
        private int completedParts = 0;
        private MediaPolicy policy = MediaPolicy.builder().build();
        private Status status = Status.INITIATED;
        private Instant createdAt;
        private Instant expiresAt;
        private Instant completedAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder organizationId(UUID organizationId) {
            this.organizationId = organizationId;
            return this;
        }

        public Builder uploadedById(UUID uploadedById) {
            this.uploadedById = uploadedById;
            return this;
        }

        public Builder sessionKey(String sessionKey) {
            this.sessionKey = sessionKey;
            return this;
        }

        public Builder originalFilename(String originalFilename) {
            this.originalFilename = originalFilename;
            return this;
        }

        public Builder contentType(String contentType) {
            this.contentType = contentType;
            return this;
        }

        public Builder totalSizeBytes(long totalSizeBytes) {
            this.totalSizeBytes = totalSizeBytes;
            return this;
        }

        public Builder totalParts(int totalParts) {
            this.totalParts = totalParts;
            return this;
        }

        public Builder completedParts(int completedParts) {
            this.completedParts = completedParts;
            return this;
        }

        public Builder policy(MediaPolicy policy) {
            this.policy = policy;
            return this;
        }

        public Builder status(Status status) {
            this.status = status;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder expiresAt(Instant expiresAt) {
            this.expiresAt = expiresAt;
            return this;
        }

        public Builder completedAt(Instant completedAt) {
            this.completedAt = completedAt;
            return this;
        }

        public UploadSession build() {
            return new UploadSession(this);
        }
    }
}
