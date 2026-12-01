package com.echoarchive.dispute.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Verification dispute domain model
 */
public class VerificationDispute {
    private final UUID id;
    private final UUID verificationCaseId;
    private final UUID claimId;
    private final UUID dispute raiserId;
    private final Status status;
    private final String reason;
    private final UUID assignedTo;
    private final Instant createdAt;
    private final Instant updatedAt;

    public enum Status {
        OPEN,
        UNDER_REVIEW,
        WAITING_RESPONSE,
        ESCALATED,
        RESOLVED,
        CLOSED
    }

    private VerificationDispute(Builder builder) {
        this.id = builder.id;
        this.verificationCaseId = builder.verificationCaseId;
        this.claimId = builder.claimId;
        this.dispute raiserId = builder.dispute raiserId;
        this.status = builder.status;
        this.reason = builder.reason;
        this.assignedTo = builder.assignedTo;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
    }

    public UUID getId() { return id; }
    public UUID getVerificationCaseId() { return verificationCaseId; }
    public UUID getClaimId() { return claimId; }
    public UUID getDispute raiserId() { return dispute raiserId; }
    public Status getStatus() { return status; }
    public String getReason() { return reason; }
    public UUID getAssignedTo() { return assignedTo; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private UUID verificationCaseId;
        private UUID claimId;
        private UUID dispute raiserId;
        private Status status = Status.OPEN;
        private String reason;
        private UUID assignedTo;
        private Instant createdAt;
        private Instant updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder verificationCaseId(UUID verificationCaseId) { this.verificationCaseId = verificationCaseId; return this; }
        public Builder claimId(UUID claimId) { this.claimId = claimId; return this; }
        public Builder dispute raiserId(UUID dispute raiserId) { this.dispute raiserId = dispute raiserId; return this; }
        public Builder status(Status status) { this.status = status; return this; }
        public Builder reason(String reason) { this.reason = reason; return this; }
        public Builder assignedTo(UUID assignedTo) { this.assignedTo = assignedTo; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(Instant updatedAt) { this.updatedAt = updatedAt; return this; }

        public VerificationDispute build() { return new VerificationDispute(this); }
    }
}
