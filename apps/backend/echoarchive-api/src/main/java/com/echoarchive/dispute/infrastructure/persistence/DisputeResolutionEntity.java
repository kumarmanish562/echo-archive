package com.echoarchive.dispute.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity for dispute resolution
 */
@Entity
@Table(name = "dispute_resolutions", indexes = {
    @Index(name = "idx_dispute_resolution_dispute", columnList = "dispute_id")
})
public class DisputeResolutionEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "dispute_id", nullable = false)
    private UUID disputeId;
    
    @Column(name = "resolved_by", nullable = false)
    private UUID resolvedBy;
    
    @Column(name = "resolution_type", nullable = false)
    private String resolutionType;
    
    @Column(name = "resolution_details")
    private String resolutionDetails;
    
    @Column(name = "resolved_at", nullable = false)
    private LocalDateTime resolvedAt;
    
    // Constructors
    public DisputeResolutionEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getDisputeId() { return disputeId; }
    public void setDisputeId(UUID disputeId) { this.disputeId = disputeId; }
    
    public UUID getResolvedBy() { return resolvedBy; }
    public void setResolvedBy(UUID resolvedBy) { this.resolvedBy = resolvedBy; }
    
    public String getResolutionType() { return resolutionType; }
    public void setResolutionType(String resolutionType) { this.resolutionType = resolutionType; }
    
    public String getResolutionDetails() { return resolutionDetails; }
    public void setResolutionDetails(String resolutionDetails) { this.resolutionDetails = resolutionDetails; }
    
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
}
