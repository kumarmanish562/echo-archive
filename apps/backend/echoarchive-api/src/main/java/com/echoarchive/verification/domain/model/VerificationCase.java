package com.echoarchive.verification.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Verification case domain model
 */
public class VerificationCase {
    private final UUID id;
    private final UUID organizationId;
    private final UUID archiveRecordId;
    private final UUID claimId;
    private final Status status;
    private final UUID assignedTo;
    private final Instant createdAt;
    private final Instant updatedAt;

    public enum Status {
        SUBMITTED,
        EVIDENCE_PENDING,
        UNDER_REVIEW,
        REVIEW_COMPLETED,
        ASSESSMENT_READY,
        DECISION_RECORDED,
        ON_HOLD,
        WITHDRAWN
    }

    private VerificationCase(Builder builder) {
        this.id = builder.id;
        this.organizationId = builder.organizationId;
        this.archiveRecordId = builder.archiveRecordId;
        this.claimId = builder.claimId;
        this.status = builder.status;
        this.assignedTo = builder.assignedTo;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getArchiveRecordId() { return archiveRecordId; }
    public UUID getClaimId() { return claimId; }
    public Status getStatus() { return status; }
    public UUID getAssignedTo() { return assignedTo; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private UUID organizationId;
        private UUID archiveRecordId;
        private UUID claimId;
        private Status status = Status.SUBMITTED;
        private UUID assignedTo;
        private Instant createdAt;
        private Instant updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder organizationId(UUID organizationId) { this.organizationId = organizationId; return this; }
        public Builder archiveRecordId(UUID archiveRecordId) { this.archiveRecordId = archiveRecordId; return this; }
        public Builder claimId(UUID claimId) { this.claimId = claimId; return this; }
        public Builder status(Status status) { this.status = status; return this; }
        public Builder assignedTo(UUID assignedTo) { this.assignedTo = assignedTo; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(Instant updatedAt) { this.updatedAt = updatedAt; return this; }

        public VerificationCase build() { return new VerificationCase(this); }
    }
}
