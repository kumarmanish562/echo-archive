package com.echoarchive.provenance.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity for provenance relationship
 */
@Entity
@Table(name = "provenance_relationships", indexes = {
    @Index(name = "idx_relationship_organization", columnList = "organization_id")
})
public class ProvenanceRelationshipEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "source_party_id", nullable = false)
    private UUID sourcePartyId;
    
    @Column(name = "target_party_id", nullable = false)
    private UUID targetPartyId;
    
    @Column(name = "relationship_type", nullable = false)
    private String relationshipType;
    
    @Column(name = "started_at")
    private LocalDateTime startedAt;
    
    @Column(name = "ended_at")
    private LocalDateTime endedAt;
    
    @Column(name = "description")
    private String description;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    // Constructors
    public ProvenanceRelationshipEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getSourcePartyId() { return sourcePartyId; }
    public void setSourcePartyId(UUID sourcePartyId) { this.sourcePartyId = sourcePartyId; }
    
    public UUID getTargetPartyId() { return targetPartyId; }
    public void setTargetPartyId(UUID targetPartyId) { this.targetPartyId = targetPartyId; }
    
    public String getRelationshipType() { return relationshipType; }
    public void setRelationshipType(String relationshipType) { this.relationshipType = relationshipType; }
    
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    
    public LocalDateTime getEndedAt() { return endedAt; }
    public void setEndedAt(LocalDateTime endedAt) { this.endedAt = endedAt; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
