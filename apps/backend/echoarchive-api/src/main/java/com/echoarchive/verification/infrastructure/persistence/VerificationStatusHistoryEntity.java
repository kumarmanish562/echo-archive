package com.echoarchive.verification.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity for verification status history
 */
@Entity
@Table(name = "verification_status_history", indexes = {
    @Index(name = "idx_verification_status_history_case", columnList = "verification_case_id")
})
public class VerificationStatusHistoryEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "verification_case_id", nullable = false)
    private UUID verificationCaseId;
    
    @Column(name = "from_status")
    private String fromStatus;
    
    @Column(name = "to_status", nullable = false)
    private String toStatus;
    
    @Column(name = "changed_by", nullable = false)
    private UUID changedBy;
    
    @Column(name = "change_reason")
    private String changeReason;
    
    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt;
    
    // Constructors
    public VerificationStatusHistoryEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getVerificationCaseId() { return verificationCaseId; }
    public void setVerificationCaseId(UUID verificationCaseId) { this.verificationCaseId = verificationCaseId; }
    
    public String getFromStatus() { return fromStatus; }
    public void setFromStatus(String fromStatus) { this.fromStatus = fromStatus; }
    
    public String getToStatus() { return toStatus; }
    public void setToStatus(String toStatus) { this.toStatus = toStatus; }
    
    public UUID getChangedBy() { return changedBy; }
    public void setChangedBy(UUID changedBy) { this.changedBy = changedBy; }
    
    public String getChangeReason() { return changeReason; }
    public void setChangeReason(String changeReason) { this.changeReason = changeReason; }
    
    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }
}
