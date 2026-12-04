package com.echoarchive.verification.domain.model;

import java.time.Instant;
import java.util.UUID;

public class VerificationAssignment {
    private final UUID id;
    private final UUID organizationId;
    private final UUID verificationCaseId;
    private final UUID reviewerId;
    private final Instant assignedAt;
    private final Instant completedAt;

    private VerificationAssignment(Builder builder) {
        this.id = builder.id;
        this.organizationId = builder.organizationId;
        this.verificationCaseId = builder.verificationCaseId;
        this.reviewerId = builder.reviewerId;
        this.assignedAt = builder.assignedAt;
        this.completedAt = builder.completedAt;
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getVerificationCaseId() { return verificationCaseId; }
    public UUID getReviewerId() { return reviewerId; }
    public Instant getAssignedAt() { return assignedAt; }
    public Instant getCompletedAt() { return completedAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private UUID organizationId;
        private UUID verificationCaseId;
        private UUID reviewerId;
        private Instant assignedAt;
        private Instant completedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder organizationId(UUID organizationId) { this.organizationId = organizationId; return this; }
        public Builder verificationCaseId(UUID verificationCaseId) { this.verificationCaseId = verificationCaseId; return this; }
        public Builder reviewerId(UUID reviewerId) { this.reviewerId = reviewerId; return this; }
        public Builder assignedAt(Instant assignedAt) { this.assignedAt = assignedAt; return this; }
        public Builder completedAt(Instant completedAt) { this.completedAt = completedAt; return this; }
        public VerificationAssignment build() { return new VerificationAssignment(this); }
    }
}
