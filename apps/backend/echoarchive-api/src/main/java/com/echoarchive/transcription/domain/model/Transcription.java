package com.echoarchive.transcription.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Transcription domain model
 */
public class Transcription {
    private final UUID id;
    private final UUID archiveRecordId;
    private final UUID mediaAssetId;
    private final UUID languageId;
    private final UUID dialectId;
    private final TranscriptionStatus status;
    private final TranscriptionSourceType sourceType;
    private final String provider;
    private final String providerVersion;
    private final Integer version;
    private final UUID parentVersionId;
    private final String fullText;
    private final UUID createdBy;
    private final Instant createdAt;
    private final Instant updatedAt;

    public enum TranscriptionStatus {
        SOURCE_AVAILABLE,
        TRANSCRIPTION_PENDING,
        TRANSCRIBING,
        DRAFT_READY,
        IN_REVIEW,
        APPROVED,
        FAILED,
        CANCELLED,
        REJECTED
    }

    public enum TranscriptionSourceType {
        MACHINE_GENERATED,
        HUMAN_CREATED,
        HUMAN_CORRECTED,
        IMPORTED
    }

    private Transcription(Builder builder) {
        this.id = builder.id;
        this.archiveRecordId = builder.archiveRecordId;
        this.mediaAssetId = builder.mediaAssetId;
        this.languageId = builder.languageId;
        this.dialectId = builder.dialectId;
        this.status = builder.status;
        this.sourceType = builder.sourceType;
        this.provider = builder.provider;
        this.providerVersion = builder.providerVersion;
        this.version = builder.version;
        this.parentVersionId = builder.parentVersionId;
        this.fullText = builder.fullText;
        this.createdBy = builder.createdBy;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getArchiveRecordId() {
        return archiveRecordId;
    }

    public UUID getMediaAssetId() {
        return mediaAssetId;
    }

    public UUID getLanguageId() {
        return languageId;
    }

    public UUID getDialectId() {
        return dialectId;
    }

    public TranscriptionStatus getStatus() {
        return status;
    }

    public TranscriptionSourceType getSourceType() {
        return sourceType;
    }

    public String getProvider() {
        return provider;
    }

    public String getProviderVersion() {
        return providerVersion;
    }

    public Integer getVersion() {
        return version;
    }

    public UUID getParentVersionId() {
        return parentVersionId;
    }

    public String getFullText() {
        return fullText;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public boolean isDraft() {
        return status == TranscriptionStatus.DRAFT_READY || status == TranscriptionStatus.IN_REVIEW;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID archiveRecordId;
        private UUID mediaAssetId;
        private UUID languageId;
        private UUID dialectId;
        private TranscriptionStatus status = TranscriptionStatus.SOURCE_AVAILABLE;
        private TranscriptionSourceType sourceType = TranscriptionSourceType.MACHINE_GENERATED;
        private String provider = "manual";
        private String providerVersion = "1.0.0";
        private Integer version = 1;
        private UUID parentVersionId;
        private String fullText;
        private UUID createdBy;
        private Instant createdAt;
        private Instant updatedAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder archiveRecordId(UUID archiveRecordId) {
            this.archiveRecordId = archiveRecordId;
            return this;
        }

        public Builder mediaAssetId(UUID mediaAssetId) {
            this.mediaAssetId = mediaAssetId;
            return this;
        }

        public Builder languageId(UUID languageId) {
            this.languageId = languageId;
            return this;
        }

        public Builder dialectId(UUID dialectId) {
            this.dialectId = dialectId;
            return this;
        }

        public Builder status(TranscriptionStatus status) {
            this.status = status;
            return this;
        }

        public Builder sourceType(TranscriptionSourceType sourceType) {
            this.sourceType = sourceType;
            return this;
        }

        public Builder provider(String provider) {
            this.provider = provider;
            return this;
        }

        public Builder providerVersion(String providerVersion) {
            this.providerVersion = providerVersion;
            return this;
        }

        public Builder version(Integer version) {
            this.version = version;
            return this;
        }

        public Builder parentVersionId(UUID parentVersionId) {
            this.parentVersionId = parentVersionId;
            return this;
        }

        public Builder fullText(String fullText) {
            this.fullText = fullText;
            return this;
        }

        public Builder createdBy(UUID createdBy) {
            this.createdBy = createdBy;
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

        public Transcription build() {
            return new Transcription(this);
        }
    }
}
