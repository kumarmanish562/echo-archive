package com.echoarchive.dispute.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity for verification dispute
 */
@Entity
@Table(name = "verification_disputes", indexes = {
    @Index(name = "idx_dispute_organization", columnList = "organization_id"),
    @Index(name = "idx_dispute_case", columnList = "verification_case_id"),
    @Index(name = "idx_dispute_claim", columnList = "claim_id"),
    @Index(name = "idx_dispute_raiser", columnList = "dispute_raiser_id"),
    @Index(name = "idx_dispute_status", columnList = "status")
})
public class VerificationDisputeEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "verification_case_id", nullable = false)
    private UUID verificationCaseId;
    
    @Column(name = "claim_id", nullable = false)
    private UUID claimId;
    
    @Column(name = "dispute_raiser_id", nullable = false)
    private UUID disputeRaiserId;
    
    @Column(name = "status", nullable = false)
    private String status;
    
    @Column(name = "reason")
    private String reason;
    
    @Column(name = "assigned_to")
    private UUID assignedTo;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    @Column(name = "updated_at")
    private Instant updatedAt;
    
    // Constructors
    public VerificationDisputeEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getVerificationCaseId() { return verificationCaseId; }
    public void setVerificationCaseId(UUID verificationCaseId) { this.verificationCaseId = verificationCaseId; }
    
    public UUID getClaimId() { return claimId; }
    public void setClaimId(UUID claimId) { this.claimId = claimId; }
    
    public UUID getDisputeRaiserId() { return disputeRaiserId; }
    public void setDisputeRaiserId(UUID disputeRaiserId) { this.disputeRaiserId = disputeRaiserId; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    
    public UUID getAssignedTo() { return assignedTo; }
    public void setAssignedTo(UUID assignedTo) { this.assignedTo = assignedTo; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
