package com.echoarchive.translation.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Translation domain model
 */
public class Translation {
    private final UUID id;
    private final UUID sourceTranscriptionId;
    private final UUID sourceTranslationId;
    private final UUID sourceLanguageId;
    private final UUID targetLanguageId;
    private final String translatedText;
    private final TranslationMethod translationMethod;
    private final String provider;
    private final String providerVersion;
    private final TranslationStatus status;
    private final Integer version;
    private final UUID createdBy;
    private final UUID reviewedBy;
    private final Instant createdAt;
    private final Instant reviewedAt;

    public enum TranslationStatus {
        SOURCE_TRANSCRIPTION,
        TRANSLATION_REQUESTED,
        TRANSLATION_PENDING,
        TRANSLATION_DRAFT,
        IN_REVIEW,
        APPROVED,
        PUBLISHED,
        REJECTED
    }

    public enum TranslationMethod {
        HUMAN_TRANSLATION,
        MACHINE_TRANSLATION,
        AI_ASSISTED_TRANSLATION,
        IMPORTED_TRANSLATION
    }

    private Translation(Builder builder) {
        this.id = builder.id;
        this.sourceTranscriptionId = builder.sourceTranscriptionId;
        this.sourceTranslationId = builder.sourceTranslationId;
        this.sourceLanguageId = builder.sourceLanguageId;
        this.targetLanguageId = builder.targetLanguageId;
        this.translatedText = builder.translatedText;
        this.translationMethod = builder.translationMethod;
        this.provider = builder.provider;
        this.providerVersion = builder.providerVersion;
        this.status = builder.status;
        this.version = builder.version;
        this.createdBy = builder.createdBy;
        this.reviewedBy = builder.reviewedBy;
        this.createdAt = builder.createdAt;
        this.reviewedAt = builder.reviewedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSourceTranscriptionId() {
        return sourceTranscriptionId;
    }

    public UUID getSourceTranslationId() {
        return sourceTranslationId;
    }

    public UUID getSourceLanguageId() {
        return sourceLanguageId;
    }

    public UUID getTargetLanguageId() {
        return targetLanguageId;
    }

    public String getTranslatedText() {
        return translatedText;
    }

    public TranslationMethod getTranslationMethod() {
        return translationMethod;
    }

    public String getProvider() {
        return provider;
    }

    public String getProviderVersion() {
        return providerVersion;
    }

    public TranslationStatus getStatus() {
        return status;
    }

    public Integer getVersion() {
        return version;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public UUID getReviewedBy() {
        return reviewedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID sourceTranscriptionId;
        private UUID sourceTranslationId;
        private UUID sourceLanguageId;
        private UUID targetLanguageId;
        private String translatedText;
        private TranslationMethod translationMethod = TranslationMethod.MACHINE_TRANSLATION;
        private String provider = "manual";
        private String providerVersion = "1.0.0";
        private TranslationStatus status = TranslationStatus.TRANSLATION_DRAFT;
        private Integer version = 1;
        private UUID createdBy;
        private UUID reviewedBy;
        private Instant createdAt;
        private Instant reviewedAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder sourceTranscriptionId(UUID sourceTranscriptionId) {
            this.sourceTranscriptionId = sourceTranscriptionId;
            return this;
        }

        public Builder sourceTranslationId(UUID sourceTranslationId) {
            this.sourceTranslationId = sourceTranslationId;
            return this;
        }

        public Builder sourceLanguageId(UUID sourceLanguageId) {
            this.sourceLanguageId = sourceLanguageId;
            return this;
        }

        public Builder targetLanguageId(UUID targetLanguageId) {
            this.targetLanguageId = targetLanguageId;
            return this;
        }

        public Builder translatedText(String translatedText) {
            this.translatedText = translatedText;
            return this;
        }

        public Builder translationMethod(TranslationMethod translationMethod) {
            this.translationMethod = translationMethod;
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

        public Builder status(TranslationStatus status) {
            this.status = status;
            return this;
        }

        public Builder version(Integer version) {
            this.version = version;
            return this;
        }

        public Builder createdBy(UUID createdBy) {
            this.createdBy = createdBy;
            return this;
        }

        public Builder reviewedBy(UUID reviewedBy) {
            this.reviewedBy = reviewedBy;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder reviewedAt(Instant reviewedAt) {
            this.reviewedAt = reviewedAt;
            return this;
        }

        public Translation build() {
            return new Translation(this);
        }
    }
}
