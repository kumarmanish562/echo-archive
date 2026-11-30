package com.echoarchive.translation.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Translation review domain model
 */
public class TranslationReview {
    private final UUID id;
    private final UUID translationId;
    private final UUID reviewedById;
    private final TranslationReviewStatus status;
    private final String comment;
    private final Instant reviewedAt;
    private final UUID previousVersionId;

    public enum TranslationReviewStatus {
        PENDING,
        APPROVED,
        REJECTED,
        CORRECTION_REQUESTED
    }

    private TranslationReview(Builder builder) {
        this.id = builder.id;
        this.translationId = builder.translationId;
        this.reviewedById = builder.reviewedById;
        this.status = builder.status;
        this.comment = builder.comment;
        this.reviewedAt = builder.reviewedAt;
        this.previousVersionId = builder.previousVersionId;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTranslationId() {
        return translationId;
    }

    public UUID getReviewedById() {
        return reviewedById;
    }

    public TranslationReviewStatus getStatus() {
        return status;
    }

    public String getComment() {
        return comment;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public UUID getPreviousVersionId() {
        return previousVersionId;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID translationId;
        private UUID reviewedById;
        private TranslationReviewStatus status = TranslationReviewStatus.PENDING;
        private String comment;
        private Instant reviewedAt;
        private UUID previousVersionId;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder translationId(UUID translationId) {
            this.translationId = translationId;
            return this;
        }

        public Builder reviewedById(UUID reviewedById) {
            this.reviewedById = reviewedById;
            return this;
        }

        public Builder status(TranslationReviewStatus status) {
            this.status = status;
            return this;
        }

        public Builder comment(String comment) {
            this.comment = comment;
            return this;
        }

        public Builder reviewedAt(Instant reviewedAt) {
            this.reviewedAt = reviewedAt;
            return this;
        }

        public Builder previousVersionId(UUID previousVersionId) {
            this.previousVersionId = previousVersionId;
            return this;
        }

        public TranslationReview build() {
            return new TranslationReview(this);
        }
    }
}
