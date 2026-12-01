package com.echoarchive.verification.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity for verification assignment
 */
@Entity
@Table(name = "verification_assignments", indexes = {
    @Index(name = "idx_verification_assignment_case", columnList = "verification_case_id"),
    @Index(name = "idx_verification_assignment_reviewer", columnList = "reviewer_id")
})
public class VerificationAssignmentEntity {
    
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
    
    @Column(name = "assigned_at", nullable = false)
    private LocalDateTime assignedAt;
    
    @Column(name = "completed_at")
    private LocalDateTime completedAt;
    
    // Constructors
    public VerificationAssignmentEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getVerificationCaseId() { return verificationCaseId; }
    public void setVerificationCaseId(UUID verificationCaseId) { this.verificationCaseId = verificationCaseId; }
    
    public UUID getReviewerId() { return reviewerId; }
    public void setReviewerId(UUID reviewerId) { this.reviewerId = reviewerId; }
    
    public LocalDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }
    
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}
