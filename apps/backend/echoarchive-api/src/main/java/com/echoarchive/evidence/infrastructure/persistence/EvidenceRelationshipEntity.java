package com.echoarchive.evidence.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity for evidence relationship
 */
@Entity
@Table(name = "evidence_relationships", indexes = {
    @Index(name = "idx_evidence_rel_source", columnList = "source_evidence_id"),
    @Index(name = "idx_evidence_rel_target", columnList = "target_evidence_id")
})
public class EvidenceRelationshipEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "source_evidence_id", nullable = false)
    private UUID sourceEvidenceId;
    
    @Column(name = "target_evidence_id", nullable = false)
    private UUID targetEvidenceId;
    
    @Column(name = "relationship_type", nullable = false)
    private String relationshipType;
    
    @Column(name = "description")
    private String description;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    // Constructors
    public EvidenceRelationshipEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getSourceEvidenceId() { return sourceEvidenceId; }
    public void setSourceEvidenceId(UUID sourceEvidenceId) { this.sourceEvidenceId = sourceEvidenceId; }
    
    public UUID getTargetEvidenceId() { return targetEvidenceId; }
    public void setTargetEvidenceId(UUID targetEvidenceId) { this.targetEvidenceId = targetEvidenceId; }
    
    public String getRelationshipType() { return relationshipType; }
    public void setRelationshipType(String relationshipType) { this.relationshipType = relationshipType; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
