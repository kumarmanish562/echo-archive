package com.echoarchive.evidence.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * JPA entity for evidence
 */
@Entity
@Table(name = "evidence", indexes = {
    @Index(name = "idx_evidence_organization", columnList = "organization_id"),
    @Index(name = "idx_evidence_record", columnList = "archive_record_id"),
    @Index(name = "idx_evidence_type", columnList = "evidence_type"),
    @Index(name = "idx_evidence_submitted_by", columnList = "submitted_by")
})
public class EvidenceEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "archive_record_id", nullable = false)
    private UUID archiveRecordId;
    
    @Column(name = "evidence_type", nullable = false)
    private String evidenceType;
    
    @Column(name = "title", nullable = false)
    private String title;
    
    @Column(name = "description")
    private String description;
    
    @Column(name = "media_asset_id")
    private UUID mediaAssetId;
    
    @Column(name = "external_source_url")
    private String externalSourceUrl;
    
    @Column(name = "publisher")
    private String publisher;
    
    @Column(name = "author")
    private String author;
    
    @Column(name = "publication_date")
    private LocalDate publicationDate;
    
    @Column(name = "reference_identifier")
    private String referenceIdentifier;
    
    @Column(name = "submitted_by", nullable = false)
    private UUID submittedBy;
    
    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    // Constructors
    public EvidenceEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getArchiveRecordId() { return archiveRecordId; }
    public void setArchiveRecordId(UUID archiveRecordId) { this.archiveRecordId = archiveRecordId; }
    
    public String getEvidenceType() { return evidenceType; }
    public void setEvidenceType(String evidenceType) { this.evidenceType = evidenceType; }
    
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    public UUID getMediaAssetId() { return mediaAssetId; }
    public void setMediaAssetId(UUID mediaAssetId) { this.mediaAssetId = mediaAssetId; }
    
    public String getExternalSourceUrl() { return externalSourceUrl; }
    public void setExternalSourceUrl(String externalSourceUrl) { this.externalSourceUrl = externalSourceUrl; }
    
    public String getPublisher() { return publisher; }
    public void setPublisher(String publisher) { this.publisher = publisher; }
    
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    
    public LocalDate getPublicationDate() { return publicationDate; }
    public void setPublicationDate(LocalDate publicationDate) { this.publicationDate = publicationDate; }
    
    public String getReferenceIdentifier() { return referenceIdentifier; }
    public void setReferenceIdentifier(String referenceIdentifier) { this.referenceIdentifier = referenceIdentifier; }
    
    public UUID getSubmittedBy() { return submittedBy; }
    public void setSubmittedBy(UUID submittedBy) { this.submittedBy = submittedBy; }
    
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
