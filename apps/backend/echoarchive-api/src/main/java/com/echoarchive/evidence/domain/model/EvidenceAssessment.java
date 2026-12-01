package com.echoarchive.evidence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Evidence assessment domain model
 */
public class EvidenceAssessment {
    private final UUID id;
    private final UUID evidenceId;
    private final UUID reviewerId;
    private final EvidenceAssessmentResult result;
    private final String relevance;
    private final String sourceReliability;
    private final String independence;
    private final String historicalContext;
    private final String limitations;
    private final String contradictions;
    private final String reviewedIndependently;
    private final UUID reviewedBy;
    private final Instant reviewedAt;

    public enum EvidenceAssessmentResult {
        SUPPORTS,
        PARTIALLY_SUPPORTS,
        CONTRADICTS,
        NEUTRAL,
        INSUFFICIENT_EVIDENCE
    }

    private EvidenceAssessment(Builder builder) {
        this.id = builder.id;
        this.evidenceId = builder.evidenceId;
        this.reviewerId = builder.reviewerId;
        this.result = builder.result;
        this.relevance = builder.relevance;
        this.sourceReliability = builder.sourceReliability;
        this.independence = builder.independence;
        this.historicalContext = builder.historicalContext;
        this.limitations = builder.limitations;
        this.contradictions = builder.contradictions;
        this.reviewedIndependently = builder.reviewedIndependently;
        this.reviewedBy = builder.reviewedBy;
        this.reviewedAt = builder.reviewedAt;
    }

    public UUID getId() { return id; }
    public UUID getEvidenceId() { return evidenceId; }
    public UUID getReviewerId() { return reviewerId; }
    public EvidenceAssessmentResult getResult() { return result; }
    public String getRelevance() { return relevance; }
    public String getSourceReliability() { return sourceReliability; }
    public String getIndependence() { return independence; }
    public String getHistoricalContext() { return historicalContext; }
    public String getLimitations() { return limitations; }
    public String getContradictions() { return contradictions; }
    public String getReviewedIndependently() { return reviewedIndependently; }
    public UUID getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private UUID evidenceId;
        private UUID reviewerId;
        private EvidenceAssessmentResult result;
        private String relevance;
        private String sourceReliability;
        private String independence;
        private String historicalContext;
        private String limitations;
        private String contradictions;
        private String reviewedIndependently = "UNKNOWN";
        private UUID reviewedBy;
        private Instant reviewedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder evidenceId(UUID evidenceId) { this.evidenceId = evidenceId; return this; }
        public Builder reviewerId(UUID reviewerId) { this.reviewerId = reviewerId; return this; }
        public Builder result(EvidenceAssessmentResult result) { this.result = result; return this; }
        public Builder relevance(String relevance) { this.relevance = relevance; return this; }
        public Builder sourceReliability(String sourceReliability) { this.sourceReliability = sourceReliability; return this; }
        public Builder independence(String independence) { this.independence = independence; return this; }
        public Builder historicalContext(String historicalContext) { this.historicalContext = historicalContext; return this; }
        public Builder limitations(String limitations) { this.limitations = limitations; return this; }
        public Builder contradictions(String contradictions) { this.contradictions = contradictions; return this; }
        public Builder reviewedIndependently(String reviewedIndependently) { this.reviewedIndependently = reviewedIndependently; return this; }
        public Builder reviewedBy(UUID reviewedBy) { this.reviewedBy = reviewedBy; return this; }
        public Builder reviewedAt(Instant reviewedAt) { this.reviewedAt = reviewedAt; return this; }

        public EvidenceAssessment build() { return new EvidenceAssessment(this); }
    }
}
