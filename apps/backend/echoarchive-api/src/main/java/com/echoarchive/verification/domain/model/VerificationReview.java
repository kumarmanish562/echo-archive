package com.echoarchive.verification.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Verification review domain model
 */
public class VerificationReview {
    private final UUID id;
    private final UUID verificationCaseId;
    private final UUID reviewerId;
    private final Assessment assessment;
    private final String findings;
    private final Double confidenceScore;
    private final Instant submittedAt;

    public enum Assessment {
        SUPPORTS,
        PARTIALLY_SUPPORTS,
        CONTRADICTS,
        INSUFFICIENT_EVIDENCE,
        UNABLE_TO_ASSESS
    }

    public enum Decision {
        VERIFIED,
        REJECTED,
        NEEDS_MORE_EVIDENCE,
        ON_HOLD
    }

    private VerificationReview(Builder builder) {
        this.id = builder.id;
        this.verificationCaseId = builder.verificationCaseId;
        this.reviewerId = builder.reviewerId;
        this.assessment = builder.assessment;
        this.findings = builder.findings;
        this.confidenceScore = builder.confidenceScore;
        this.submittedAt = builder.submittedAt;
    }

    public UUID getId() { return id; }
    public UUID getVerificationCaseId() { return verificationCaseId; }
    public UUID getReviewerId() { return reviewerId; }
    public Assessment getAssessment() { return assessment; }
    public String getFindings() { return findings; }
    public Double getConfidenceScore() { return confidenceScore; }
    public Instant getSubmittedAt() { return submittedAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private UUID verificationCaseId;
        private UUID reviewerId;
        private Assessment assessment;
        private String findings;
        private Double confidenceScore;
        private Instant submittedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder verificationCaseId(UUID verificationCaseId) { this.verificationCaseId = verificationCaseId; return this; }
        public Builder reviewerId(UUID reviewerId) { this.reviewerId = reviewerId; return this; }
        public Builder assessment(Assessment assessment) { this.assessment = assessment; return this; }
        public Builder findings(String findings) { this.findings = findings; return this; }
        public Builder confidenceScore(Double confidenceScore) { this.confidenceScore = confidenceScore; return this; }
        public Builder submittedAt(Instant submittedAt) { this.submittedAt = submittedAt; return this; }

        public VerificationReview build() { return new VerificationReview(this); }
    }
}
