package com.echoarchive.verification.domain.model;

import java.time.Instant;
import java.util.UUID;

public class ReviewerExpertise {
    private final UUID id;
    private final UUID organizationId;
    private final UUID reviewerId;
    private final String domain;
    private final String certification;
    private final Integer yearsOfExperience;
    private final Boolean verified;
    private final Instant createdAt;

    private ReviewerExpertise(Builder builder) {
        this.id = builder.id;
        this.organizationId = builder.organizationId;
        this.reviewerId = builder.reviewerId;
        this.domain = builder.domain;
        this.certification = builder.certification;
        this.yearsOfExperience = builder.yearsOfExperience;
        this.verified = builder.verified;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getReviewerId() { return reviewerId; }
    public String getDomain() { return domain; }
    public String getCertification() { return certification; }
    public Integer getYearsOfExperience() { return yearsOfExperience; }
    public Boolean getVerified() { return verified; }
    public Instant getCreatedAt() { return createdAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private UUID organizationId;
        private UUID reviewerId;
        private String domain;
        private String certification;
        private Integer yearsOfExperience;
        private Boolean verified;
        private Instant createdAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder organizationId(UUID organizationId) { this.organizationId = organizationId; return this; }
        public Builder reviewerId(UUID reviewerId) { this.reviewerId = reviewerId; return this; }
        public Builder domain(String domain) { this.domain = domain; return this; }
        public Builder certification(String certification) { this.certification = certification; return this; }
        public Builder yearsOfExperience(Integer yearsOfExperience) { this.yearsOfExperience = yearsOfExperience; return this; }
        public Builder verified(Boolean verified) { this.verified = verified; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public ReviewerExpertise build() { return new ReviewerExpertise(this); }
    }
}
