package com.echoarchive.transcription.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Transcription segment domain model
 */
public class TranscriptionSegment {
    private final UUID id;
    private final UUID transcriptionId;
    private final Integer sequenceNumber;
    private final Long startTimeMs;
    private final Long endTimeMs;
    private final String text;
    private final String speakerLabel;
    private final Double confidence;
    private final UUID terminologyEntryId;
    private final Instant createdAt;

    private TranscriptionSegment(Builder builder) {
        this.id = builder.id;
        this.transcriptionId = builder.transcriptionId;
        this.sequenceNumber = builder.sequenceNumber;
        this.startTimeMs = builder.startTimeMs;
        this.endTimeMs = builder.endTimeMs;
        this.text = builder.text;
        this.speakerLabel = builder.speakerLabel;
        this.confidence = builder.confidence;
        this.terminologyEntryId = builder.terminologyEntryId;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTranscriptionId() {
        return transcriptionId;
    }

    public Integer getSequenceNumber() {
        return sequenceNumber;
    }

    public Long getStartTimeMs() {
        return startTimeMs;
    }

    public Long getEndTimeMs() {
        return endTimeMs;
    }

    public String getText() {
        return text;
    }

    public String getSpeakerLabel() {
        return speakerLabel;
    }

    public Double getConfidence() {
        return confidence;
    }

    public UUID getTerminologyEntryId() {
        return terminologyEntryId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID transcriptionId;
        private Integer sequenceNumber;
        private Long startTimeMs;
        private Long endTimeMs;
        private String text;
        private String speakerLabel;
        private Double confidence;
        private UUID terminologyEntryId;
        private Instant createdAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder transcriptionId(UUID transcriptionId) {
            this.transcriptionId = transcriptionId;
            return this;
        }

        public Builder sequenceNumber(Integer sequenceNumber) {
            this.sequenceNumber = sequenceNumber;
            return this;
        }

        public Builder startTimeMs(Long startTimeMs) {
            this.startTimeMs = startTimeMs;
            return this;
        }

        public Builder endTimeMs(Long endTimeMs) {
            this.endTimeMs = endTimeMs;
            return this;
        }

        public Builder text(String text) {
            this.text = text;
            return this;
        }

        public Builder speakerLabel(String speakerLabel) {
            this.speakerLabel = speakerLabel;
            return this;
        }

        public Builder confidence(Double confidence) {
            this.confidence = confidence;
            return this;
        }

        public Builder terminologyEntryId(UUID terminologyEntryId) {
            this.terminologyEntryId = terminologyEntryId;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public TranscriptionSegment build() {
            return new TranscriptionSegment(this);
        }
    }
}
