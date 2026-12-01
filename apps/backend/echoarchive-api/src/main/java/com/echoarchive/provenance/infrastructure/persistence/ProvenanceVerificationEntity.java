package com.echoarchive.provenance.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity for provenance verification
 */
@Entity
@Table(name = "provenance_verification", indexes = {
    @Index(name = "idx_provenance_verification_record", columnList = "provenance_record_id")
})
public class ProvenanceVerificationEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "provenance_record_id", nullable = false)
    private UUID provenanceRecordId;
    
    @Column(name = "verified_by", nullable = false)
    private UUID verifiedBy;
    
    @Column(name = "verified_at", nullable = false)
    private LocalDateTime verifiedAt;
    
    @Column(name = "verification_method", nullable = false)
    private String verificationMethod;
    
    @Column(name = "confidence_score")
    private Double confidenceScore;
    
    @Column(name = "notes")
    private String notes;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    // Constructors
    public ProvenanceVerificationEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getProvenanceRecordId() { return provenanceRecordId; }
    public void setProvenanceRecordId(UUID provenanceRecordId) { this.provenanceRecordId = provenanceRecordId; }
    
    public UUID getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(UUID verifiedBy) { this.verifiedBy = verifiedBy; }
    
    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
    
    public String getVerificationMethod() { return verificationMethod; }
    public void setVerificationMethod(String verificationMethod) { this.verificationMethod = verificationMethod; }
    
    public Double getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(Double confidenceScore) { this.confidenceScore = confidenceScore; }
    
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
