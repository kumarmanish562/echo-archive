package com.echoarchive.processing.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Processing event for audit trail
 */
public class ProcessingEvent {
    private final UUID id;
    private final UUID jobId;
    private final ProcessingEventType eventType;
    private final ProcessingStatus previousStatus;
    private final ProcessingStatus newStatus;
    private final String details;
    private final Instant createdAt;

    public enum ProcessingEventType {
        JOB_CREATED,
        JOB_STARTED,
        JOB_COMPLETED,
        JOB_FAILED,
        JOB_CANCELLED,
        JOB_RETRY,
        JOB_RECOVERED,
        RESULT_CREATED,
        RESULT_REVIEWED,
        ARTIFACT_CREATED
    }

    private ProcessingEvent(Builder builder) {
        this.id = builder.id;
        this.jobId = builder.jobId;
        this.eventType = builder.eventType;
        this.previousStatus = builder.previousStatus;
        this.newStatus = builder.newStatus;
        this.details = builder.details;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getJobId() {
        return jobId;
    }

    public ProcessingEventType getEventType() {
        return eventType;
    }

    public ProcessingStatus getPreviousStatus() {
        return previousStatus;
    }

    public ProcessingStatus getNewStatus() {
        return newStatus;
    }

    public String getDetails() {
        return details;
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
        private ProcessingEventType eventType;
        private ProcessingStatus previousStatus;
        private ProcessingStatus newStatus;
        private String details;
        private Instant createdAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder jobId(UUID jobId) {
            this.jobId = jobId;
            return this;
        }

        public Builder eventType(ProcessingEventType eventType) {
            this.eventType = eventType;
            return this;
        }

        public Builder previousStatus(ProcessingStatus previousStatus) {
            this.previousStatus = previousStatus;
            return this;
        }

        public Builder newStatus(ProcessingStatus newStatus) {
            this.newStatus = newStatus;
            return this;
        }

        public Builder details(String details) {
            this.details = details;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public ProcessingEvent build() {
            return new ProcessingEvent(this);
        }
    }
}
