package com.echoarchive.provenance.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity for provenance record
 */
@Entity
@Table(name = "provenance_records", indexes = {
    @Index(name = "idx_provenance_organization", columnList = "organization_id"),
    @Index(name = "idx_provenance_record", columnList = "archive_record_id"),
    @Index(name = "idx_provenance_media", columnList = "media_asset_id")
})
public class ProvenanceRecordEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "archive_record_id", nullable = false)
    private UUID archiveRecordId;
    
    @Column(name = "media_asset_id")
    private UUID mediaAssetId;
    
    @Column(name = "source_type", nullable = false)
    private String sourceType;
    
    @Column(name = "source_name")
    private String sourceName;
    
    @Column(name = "collection_date")
    private LocalDateTime collectionDate;
    
    @Column(name = "collection_date_precision")
    private String collectionDatePrecision;
    
    @Column(name = "original_creation_date")
    private LocalDateTime originalCreationDate;
    
    @Column(name = "creation_date_precision")
    private String creationDatePrecision;
    
    @Column(name = "collection_location", columnDefinition = "GEOMETRY(POINT, 4326)")
    private String collectionLocation;
    
    @Column(name = "acquisition_method")
    private String acquisitionMethod;
    
    @Column(name = "attribution_statement")
    private String attributionStatement;
    
    @Column(name = "rights_reference")
    private String rightsReference;
    
    @Column(name = "confidence")
    private Double confidence;
    
    @Column(name = "notes")
    private String notes;
    
    @Column(name = "created_by", nullable = false)
    private UUID createdBy;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    @Column(name = "updated_at")
    private Instant updatedAt;
    
    // Constructors
    public ProvenanceRecordEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getArchiveRecordId() { return archiveRecordId; }
    public void setArchiveRecordId(UUID archiveRecordId) { this.archiveRecordId = archiveRecordId; }
    
    public UUID getMediaAssetId() { return mediaAssetId; }
    public void setMediaAssetId(UUID mediaAssetId) { this.mediaAssetId = mediaAssetId; }
    
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    
    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }
    
    public LocalDateTime getCollectionDate() { return collectionDate; }
    public void setCollectionDate(LocalDateTime collectionDate) { this.collectionDate = collectionDate; }
    
    public String getCollectionDatePrecision() { return collectionDatePrecision; }
    public void setCollectionDatePrecision(String collectionDatePrecision) { this.collectionDatePrecision = collectionDatePrecision; }
    
    public LocalDateTime getOriginalCreationDate() { return originalCreationDate; }
    public void setOriginalCreationDate(LocalDateTime originalCreationDate) { this.originalCreationDate = originalCreationDate; }
    
    public String getCreationDatePrecision() { return creationDatePrecision; }
    public void setCreationDatePrecision(String creationDatePrecision) { this.creationDatePrecision = creationDatePrecision; }
    
    public String getCollectionLocation() { return collectionLocation; }
    public void setCollectionLocation(String collectionLocation) { this.collectionLocation = collectionLocation; }
    
    public String getAcquisitionMethod() { return acquisitionMethod; }
    public void setAcquisitionMethod(String acquisitionMethod) { this.acquisitionMethod = acquisitionMethod; }
    
    public String getAttributionStatement() { return attributionStatement; }
    public void setAttributionStatement(String attributionStatement) { this.attributionStatement = attributionStatement; }
    
    public String getRightReference() { return rightsReference; }
    public void setRightReference(String rightsReference) { this.rightsReference = rightsReference; }
    
    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }
    
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    
    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
