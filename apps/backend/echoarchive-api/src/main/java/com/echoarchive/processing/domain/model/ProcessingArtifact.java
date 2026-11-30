package com.echoarchive.processing.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Processing artifact domain model for stored derivatives
 */
public class ProcessingArtifact {
    private final UUID id;
    private final UUID jobId;
    private final UUID sourceAssetId;
    private final String objectKey;
    private final String artifactType;
    private final String mimeType;
    private final long fileSizeBytes;
    private final String checksumSha256;
    private final Instant createdAt;

    private ProcessingArtifact(Builder builder) {
        this.id = builder.id;
        this.jobId = builder.jobId;
        this.sourceAssetId = builder.sourceAssetId;
        this.objectKey = builder.objectKey;
        this.artifactType = builder.artifactType;
        this.mimeType = builder.mimeType;
        this.fileSizeBytes = builder.fileSizeBytes;
        this.checksumSha256 = builder.checksumSha256;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getJobId() {
        return jobId;
    }

    public UUID getSourceAssetId() {
        return sourceAssetId;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public String getArtifactType() {
        return artifactType;
    }

    public String getMimeType() {
        return mimeType;
    }

    public long getFileSizeBytes() {
        return fileSizeBytes;
    }

    public String getChecksumSha256() {
        return checksumSha256;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID jobId;
        private UUID sourceAssetId;
        private String objectKey;
        private String artifactType;
        private String mimeType;
        private long fileSizeBytes;
        private String checksumSha256;
        private Instant createdAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder jobId(UUID jobId) {
            this.jobId = jobId;
            return this;
        }

        public Builder sourceAssetId(UUID sourceAssetId) {
            this.sourceAssetId = sourceAssetId;
            return this;
        }

        public Builder objectKey(String objectKey) {
            this.objectKey = objectKey;
            return this;
        }

        public Builder artifactType(String artifactType) {
            this.artifactType = artifactType;
            return this;
        }

        public Builder mimeType(String mimeType) {
            this.mimeType = mimeType;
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

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public ProcessingArtifact build() {
            return new ProcessingArtifact(this);
        }
    }
}
