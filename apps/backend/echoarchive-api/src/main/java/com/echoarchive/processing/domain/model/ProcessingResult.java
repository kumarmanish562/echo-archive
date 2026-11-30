package com.echoarchive.processing.domain.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Processing result domain model
 */
public class ProcessingResult {
    private final UUID id;
    private final UUID jobId;
    private final UUID mediaAssetId;
    private final String resultType;
    private final int resultVersion;
    private final ProcessingResultStatus status;
    private final Map<String, Object> contentJson;
    private final String textContent;
    private final Map<String, Object> metadata;
    private final Instant createdAt;

    public enum ProcessingResultStatus {
        REVIEW_PENDING,
        APPROVED,
        REJECTED
    }

    private ProcessingResult(Builder builder) {
        this.id = builder.id;
        this.jobId = builder.jobId;
        this.mediaAssetId = builder.mediaAssetId;
        this.resultType = builder.resultType;
        this.resultVersion = builder.resultVersion;
        this.status = builder.status;
        this.contentJson = builder.contentJson;
        this.textContent = builder.textContent;
        this.metadata = builder.metadata;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getJobId() {
        return jobId;
    }

    public UUID getMediaAssetId() {
        return mediaAssetId;
    }

    public String getResultType() {
        return resultType;
    }

    public int getResultVersion() {
        return resultVersion;
    }

    public ProcessingResultStatus getStatus() {
        return status;
    }

    public Map<String, Object> getContentJson() {
        return contentJson;
    }

    public String getTextContent() {
        return textContent;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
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
        private UUID mediaAssetId;
        private String resultType;
        private int resultVersion = 1;
        private ProcessingResultStatus status = ProcessingResultStatus.REVIEW_PENDING;
        private Map<String, Object> contentJson;
        private String textContent;
        private Map<String, Object> metadata;
        private Instant createdAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder jobId(UUID jobId) {
            this.jobId = jobId;
            return this;
        }

        public Builder mediaAssetId(UUID mediaAssetId) {
            this.mediaAssetId = mediaAssetId;
            return this;
        }

        public Builder resultType(String resultType) {
            this.resultType = resultType;
            return this;
        }

        public Builder resultVersion(int resultVersion) {
            this.resultVersion = resultVersion;
            return this;
        }

        public Builder status(ProcessingResultStatus status) {
            this.status = status;
            return this;
        }

        public Builder contentJson(Map<String, Object> contentJson) {
            this.contentJson = contentJson;
            return this;
        }

        public Builder textContent(String textContent) {
            this.textContent = textContent;
            return this;
        }

        public Builder metadata(Map<String, Object> metadata) {
            this.metadata = metadata;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public ProcessingResult build() {
            return new ProcessingResult(this);
        }
    }
}
