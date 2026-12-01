package com.echoarchive.verification.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity for verification case
 */
@Entity
@Table(name = "verification_cases", indexes = {
    @Index(name = "idx_verification_case_organization", columnList = "organization_id"),
    @Index(name = "idx_verification_case_record", columnList = "archive_record_id"),
    @Index(name = "idx_verification_case_claim", columnList = "claim_id"),
    @Index(name = "idx_verification_case_status", columnList = "status"),
    @Index(name = "idx_verification_case_assigned_to", columnList = "assigned_to")
})
public class VerificationCaseEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "archive_record_id", nullable = false)
    private UUID archiveRecordId;
    
    @Column(name = "claim_id", nullable = false)
    private UUID claimId;
    
    @Column(name = "status", nullable = false)
    private String status;
    
    @Column(name = "assigned_to")
    private UUID assignedTo;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    @Column(name = "updated_at")
    private Instant updatedAt;
    
    // Constructors
    public VerificationCaseEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getArchiveRecordId() { return archiveRecordId; }
    public void setArchiveRecordId(UUID archiveRecordId) { this.archiveRecordId = archiveRecordId; }
    
    public UUID getClaimId() { return claimId; }
    public void setClaimId(UUID claimId) { this.claimId = claimId; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    public UUID getAssignedTo() { return assignedTo; }
    public void setAssignedTo(UUID assignedTo) { this.assignedTo = assignedTo; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
