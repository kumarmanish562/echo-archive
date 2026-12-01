package com.echoarchive.evidence.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity for evidence assessment
 */
@Entity
@Table(name = "evidence_assessments", indexes = {
    @Index(name = "idx_evidence_assessment_evidence", columnList = "evidence_id"),
    @Index(name = "idx_evidence_assessment_assessed_by", columnList = "assessed_by")
})
public class EvidenceAssessmentEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "evidence_id", nullable = false)
    private UUID evidenceId;
    
    @Column(name = "assessed_by", nullable = false)
    private UUID assessedBy;
    
    @Column(name = "assessment_score")
    private Double assessmentScore;
    
    @Column(name = "reliability_score")
    private Double reliabilityScore;
    
    @Column(name = "relevance_score")
    private Double relevanceScore;
    
    @Column(name = "overall_assessment")
    private String overallAssessment;
    
    @Column(name = "findings")
    private String findings;
    
    @Column(name = "method_used")
    private String methodUsed;
    
    @Column(name = "confidence_level")
    private String confidenceLevel;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    // Constructors
    public EvidenceAssessmentEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getEvidenceId() { return evidenceId; }
    public void setEvidenceId(UUID evidenceId) { this.evidenceId = evidenceId; }
    
    public UUID getAssessedBy() { return assessedBy; }
    public void setAssessedBy(UUID assessedBy) { this.assessedBy = assessedBy; }
    
    public Double getAssessmentScore() { return assessmentScore; }
    public void setAssessmentScore(Double assessmentScore) { this.assessmentScore = assessmentScore; }
    
    public Double getReliabilityScore() { return reliabilityScore; }
    public void setReliabilityScore(Double reliabilityScore) { this.reliabilityScore = reliabilityScore; }
    
    public Double getRelevanceScore() { return relevanceScore; }
    public void setRelevanceScore(Double relevanceScore) { this.relevanceScore = relevanceScore; }
    
    public String getOverallAssessment() { return overallAssessment; }
    public void setOverallAssessment(String overallAssessment) { this.overallAssessment = overallAssessment; }
    
    public String getFindings() { return findings; }
    public void setFindings(String findings) { this.findings = findings; }
    
    public String getMethodUsed() { return methodUsed; }
    public void setMethodUsed(String methodUsed) { this.methodUsed = methodUsed; }
    
    public String getConfidenceLevel() { return confidenceLevel; }
    public void setConfidenceLevel(String confidenceLevel) { this.confidenceLevel = confidenceLevel; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
