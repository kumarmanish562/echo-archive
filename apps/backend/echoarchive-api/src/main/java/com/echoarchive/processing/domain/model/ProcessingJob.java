package com.echoarchive.processing.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Processing job domain model
 */
public class ProcessingJob {
    private final UUID id;
    private final UUID organizationId;
    private final UUID mediaAssetId;
    private final ProcessingType processingType;
    private final String processorVersion;
    private final ProcessingStatus status;
    private final int attemptCount;
    private final int maxAttempts;
    private final Instant startedAt;
    private final Instant completedAt;
    private final Instant nextRetryAt;
    private final String errorCode;
    private final String errorMessage;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final long version;

    public enum Priority {
        LOW(10),
        NORMAL(5),
        HIGH(1);

        private final int value;

        Priority(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }
    }

    private ProcessingJob(Builder builder) {
        this.id = builder.id;
        this.organizationId = builder.organizationId;
        this.mediaAssetId = builder.mediaAssetId;
        this.processingType = builder.processingType;
        this.processorVersion = builder.processorVersion;
        this.status = builder.status;
        this.attemptCount = builder.attemptCount;
        this.maxAttempts = builder.maxAttempts;
        this.startedAt = builder.startedAt;
        this.completedAt = builder.completedAt;
        this.nextRetryAt = builder.nextRetryAt;
        this.errorCode = builder.errorCode;
        this.errorMessage = builder.errorMessage;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
        this.version = builder.version;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrganizationId() {
        return organizationId;
    }

    public UUID getMediaAssetId() {
        return mediaAssetId;
    }

    public ProcessingType getProcessingType() {
        return processingType;
    }

    public String getProcessorVersion() {
        return processorVersion;
    }

    public ProcessingStatus getStatus() {
        return status;
    }

    public int getAttemptCount() {
        return attemptCount;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Instant getNextRetryAt() {
        return nextRetryAt;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public long getVersion() {
        return version;
    }

    public boolean isRetriable() {
        return status.isRetriable() && attemptCount < maxAttempts;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID organizationId;
        private UUID mediaAssetId;
        private ProcessingType processingType;
        private String processorVersion = "1.0.0";
        private ProcessingStatus status = ProcessingStatus.QUEUED;
        private int attemptCount = 0;
        private int maxAttempts = 5;
        private Instant startedAt;
        private Instant completedAt;
        private Instant nextRetryAt;
        private String errorCode;
        private String errorMessage;
        private Instant createdAt;
        private Instant updatedAt;
        private long version = 1;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder organizationId(UUID organizationId) {
            this.organizationId = organizationId;
            return this;
        }

        public Builder mediaAssetId(UUID mediaAssetId) {
            this.mediaAssetId = mediaAssetId;
            return this;
        }

        public Builder processingType(ProcessingType processingType) {
            this.processingType = processingType;
            return this;
        }

        public Builder processorVersion(String processorVersion) {
            this.processorVersion = processorVersion;
            return this;
        }

        public Builder status(ProcessingStatus status) {
            this.status = status;
            return this;
        }

        public Builder attemptCount(int attemptCount) {
            this.attemptCount = attemptCount;
            return this;
        }

        public Builder maxAttempts(int maxAttempts) {
            this.maxAttempts = maxAttempts;
            return this;
        }

        public Builder startedAt(Instant startedAt) {
            this.startedAt = startedAt;
            return this;
        }

        public Builder completedAt(Instant completedAt) {
            this.completedAt = completedAt;
            return this;
        }

        public Builder nextRetryAt(Instant nextRetryAt) {
            this.nextRetryAt = nextRetryAt;
            return this;
        }

        public Builder errorCode(String errorCode) {
            this.errorCode = errorCode;
            return this;
        }

        public Builder errorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder updatedAt(Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public Builder version(long version) {
            this.version = version;
            return this;
        }

        public ProcessingJob build() {
            return new ProcessingJob(this);
        }
    }
}
