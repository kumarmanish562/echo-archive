package com.echoarchive.dispute.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity for dispute timeline
 */
@Entity
@Table(name = "dispute_timeline", indexes = {
    @Index(name = "idx_dispute_timeline_dispute", columnList = "dispute_id"),
    @Index(name = "idx_dispute_timeline_event", columnList = "event_type")
})
public class DisputeTimelineEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "dispute_id", nullable = false)
    private UUID disputeId;
    
    @Column(name = "event_type", nullable = false)
    private String eventType;
    
    @Column(name = "event_details")
    private String eventDetails;
    
    @Column(name = "affected_by")
    private UUID affectedBy;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    // Constructors
    public DisputeTimelineEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getDisputeId() { return disputeId; }
    public void setDisputeId(UUID disputeId) { this.disputeId = disputeId; }
    
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    
    public String getEventDetails() { return eventDetails; }
    public void setEventDetails(String eventDetails) { this.eventDetails = eventDetails; }
    
    public UUID getAffectedBy() { return affectedBy; }
    public void setAffectedBy(UUID affectedBy) { this.affectedBy = affectedBy; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
