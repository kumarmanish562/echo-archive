package com.echoarchive.verification.domain.model;

import java.time.Instant;
import java.util.UUID;

public class VerificationDecision {
    private final UUID id;
    private final UUID organizationId;
    private final UUID verificationCaseId;
    private final VerificationReview.Decision decision;
    private final String rationale;
    private final Instant recordedAt;
    private final UUID recordedBy;

    private VerificationDecision(Builder builder) {
        this.id = builder.id;
        this.organizationId = builder.organizationId;
        this.verificationCaseId = builder.verificationCaseId;
        this.decision = builder.decision;
        this.rationale = builder.rationale;
        this.recordedAt = builder.recordedAt;
        this.recordedBy = builder.recordedBy;
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getVerificationCaseId() { return verificationCaseId; }
    public VerificationReview.Decision getDecision() { return decision; }
    public String getRationale() { return rationale; }
    public Instant getRecordedAt() { return recordedAt; }
    public UUID getRecordedBy() { return recordedBy; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private UUID organizationId;
        private UUID verificationCaseId;
        private VerificationReview.Decision decision;
        private String rationale;
        private Instant recordedAt;
        private UUID recordedBy;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder organizationId(UUID organizationId) { this.organizationId = organizationId; return this; }
        public Builder verificationCaseId(UUID verificationCaseId) { this.verificationCaseId = verificationCaseId; return this; }
        public Builder decision(VerificationReview.Decision decision) { this.decision = decision; return this; }
        public Builder rationale(String rationale) { this.rationale = rationale; return this; }
        public Builder recordedAt(Instant recordedAt) { this.recordedAt = recordedAt; return this; }
        public Builder recordedBy(UUID recordedBy) { this.recordedBy = recordedBy; return this; }
        public VerificationDecision build() { return new VerificationDecision(this); }
    }
}
