package com.echoarchive.transcription.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Transcription review domain model
 */
public class TranscriptionReview {
    private final UUID id;
    private final UUID transcriptionId;
    private final UUID reviewedById;
    private final TranscriptionReviewStatus status;
    private final String comment;
    private final Instant reviewedAt;
    private final UUID previousVersionId;

    public enum TranscriptionReviewStatus {
        PENDING,
        APPROVED,
        REJECTED,
        CORRECTION_REQUESTED
    }

    private TranscriptionReview(Builder builder) {
        this.id = builder.id;
        this.transcriptionId = builder.transcriptionId;
        this.reviewedById = builder.reviewedById;
        this.status = builder.status;
        this.comment = builder.comment;
        this.reviewedAt = builder.reviewedAt;
        this.previousVersionId = builder.previousVersionId;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTranscriptionId() {
        return transcriptionId;
    }

    public UUID getReviewedById() {
        return reviewedById;
    }

    public TranscriptionReviewStatus getStatus() {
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
        private UUID transcriptionId;
        private UUID reviewedById;
        private TranscriptionReviewStatus status = TranscriptionReviewStatus.PENDING;
        private String comment;
        private Instant reviewedAt;
        private UUID previousVersionId;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder transcriptionId(UUID transcriptionId) {
            this.transcriptionId = transcriptionId;
            return this;
        }

        public Builder reviewedById(UUID reviewedById) {
            this.reviewedById = reviewedById;
            return this;
        }

        public Builder status(TranscriptionReviewStatus status) {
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

        public TranscriptionReview build() {
            return new TranscriptionReview(this);
        }
    }
}
