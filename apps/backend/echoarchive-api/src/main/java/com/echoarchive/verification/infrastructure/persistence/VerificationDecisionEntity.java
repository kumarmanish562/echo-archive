package com.echoarchive.verification.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity for verification decision
 */
@Entity
@Table(name = "verification_decisions", indexes = {
    @Index(name = "idx_verification_decision_case", columnList = "verification_case_id")
})
public class VerificationDecisionEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "verification_case_id", nullable = false)
    private UUID verificationCaseId;
    
    @Column(name = "decision", nullable = false)
    private String decision;
    
    @Column(name = "rationale")
    private String rationale;
    
    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt;
    
    @Column(name = "recorded_by", nullable = false)
    private UUID recordedBy;
    
    // Constructors
    public VerificationDecisionEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getVerificationCaseId() { return verificationCaseId; }
    public void setVerificationCaseId(UUID verificationCaseId) { this.verificationCaseId = verificationCaseId; }
    
    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }
    
    public String getRationale() { return rationale; }
    public void setRationale(String rationale) { this.rationale = rationale; }
    
    public LocalDateTime getRecordedAt() { return recordedAt; }
    public void setRecordedAt(LocalDateTime recordedAt) { this.recordedAt = recordedAt; }
    
    public UUID getRecordedBy() { return recordedBy; }
    public void setRecordedBy(UUID recordedBy) { this.recordedBy = recordedBy; }
}
