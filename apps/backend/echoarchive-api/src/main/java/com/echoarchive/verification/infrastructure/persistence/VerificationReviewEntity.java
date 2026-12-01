package com.echoarchive.verification.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity for verification review
 */
@Entity
@Table(name = "verification_reviews", indexes = {
    @Index(name = "idx_verification_review_case", columnList = "verification_case_id"),
    @Index(name = "idx_verification_review_reviewer", columnList = "reviewer_id")
})
public class VerificationReviewEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "verification_case_id", nullable = false)
    private UUID verificationCaseId;
    
    @Column(name = "reviewer_id", nullable = false)
    private UUID reviewerId;
    
    @Column(name = "assessment")
    private String assessment;
    
    @Column(name = "findings")
    private String findings;
    
    @Column(name = "confidence_score")
    private Double confidenceScore;
    
    @Column(name = "submitted_at", nullable = false)
    private LocalDateTime submittedAt;
    
    // Constructors
    public VerificationReviewEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getVerificationCaseId() { return verificationCaseId; }
    public void setVerificationCaseId(UUID verificationCaseId) { this.verificationCaseId = verificationCaseId; }
    
    public UUID getReviewerId() { return reviewerId; }
    public void setReviewerId(UUID reviewerId) { this.reviewerId = reviewerId; }
    
    public String getAssessment() { return assessment; }
    public void setAssessment(String assessment) { this.assessment = assessment; }
    
    public String getFindings() { return findings; }
    public void setFindings(String findings) { this.findings = findings; }
    
    public Double getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(Double confidenceScore) { this.confidenceScore = confidenceScore; }
    
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
}
