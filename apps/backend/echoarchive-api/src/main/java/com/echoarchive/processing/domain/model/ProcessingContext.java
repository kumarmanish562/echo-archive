package com.echoarchive.processing.domain.model;

import java.util.Map;
import java.util.UUID;

/**
 * Context for processing operations
 */
public class ProcessingContext {
    private final UUID mediaAssetId;
    private final UUID organizationId;
    private final String objectKey;
    private final String bucketName;
    private final String mimeType;
    private final Map<String, Object> configuration;
    private final boolean cancellationRequested;

    private ProcessingContext(Builder builder) {
        this.mediaAssetId = builder.mediaAssetId;
        this.organizationId = builder.organizationId;
        this.objectKey = builder.objectKey;
        this.bucketName = builder.bucketName;
        this.mimeType = builder.mimeType;
        this.configuration = builder.configuration;
        this.cancellationRequested = builder.cancellationRequested;
    }

    public UUID getMediaAssetId() {
        return mediaAssetId;
    }

    public UUID getOrganizationId() {
        return organizationId;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public String getBucketName() {
        return bucketName;
    }

    public String getMimeType() {
        return mimeType;
    }

    public Map<String, Object> getConfiguration() {
        return configuration;
    }

    public boolean isCancellationRequested() {
        return cancellationRequested;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID mediaAssetId;
        private UUID organizationId;
        private String objectKey;
        private String bucketName;
        private String mimeType;
        private Map<String, Object> configuration;
        private boolean cancellationRequested;

        public Builder mediaAssetId(UUID mediaAssetId) {
            this.mediaAssetId = mediaAssetId;
            return this;
        }

        public Builder organizationId(UUID organizationId) {
            this.organizationId = organizationId;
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

        public Builder mimeType(String mimeType) {
            this.mimeType = mimeType;
            return this;
        }

        public Builder configuration(Map<String, Object> configuration) {
            this.configuration = configuration;
            return this;
        }

        public Builder cancellationRequested(boolean cancellationRequested) {
            this.cancellationRequested = cancellationRequested;
            return this;
        }

        public ProcessingContext build() {
            return new ProcessingContext(this);
        }
    }
}
