package com.echoarchive.dispute.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity for dispute escalation
 */
@Entity
@Table(name = "dispute_escalations", indexes = {
    @Index(name = "idx_dispute_escalation_dispute", columnList = "dispute_id"),
    @Index(name = "idx_dispute_escalation_level", columnList = "escalation_level")
})
public class DisputeEscalationEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "dispute_id", nullable = false)
    private UUID disputeId;
    
    @Column(name = "escalated_by", nullable = false)
    private UUID escalatedBy;
    
    @Column(name = "escalation_level", nullable = false)
    private String escalationLevel;
    
    @Column(name = "assigned_to")
    private UUID assignedTo;
    
    @Column(name = "notes")
    private String notes;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    // Constructors
    public DisputeEscalationEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getDisputeId() { return disputeId; }
    public void setDisputeId(UUID disputeId) { this.disputeId = disputeId; }
    
    public UUID getEscalatedBy() { return escalatedBy; }
    public void setEscalatedBy(UUID escalatedBy) { this.escalatedBy = escalatedBy; }
    
    public String getEscalationLevel() { return escalationLevel; }
    public void setEscalationLevel(String escalationLevel) { this.escalationLevel = escalationLevel; }
    
    public UUID getAssignedTo() { return assignedTo; }
    public void setAssignedTo(UUID assignedTo) { this.assignedTo = assignedTo; }
    
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
