package com.echoarchive.provenance.domain.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Provenance record domain model
 */
public class ProvenanceRecord {
    private final UUID id;
    private final UUID organizationId;
    private final UUID archiveRecordId;
    private final UUID mediaAssetId;
    private final String sourceType;
    private final String sourceName;
    private final LocalDate collectionDate;
    private final String collectionDatePrecision;
    private final LocalDate originalCreationDate;
    private final String creationDatePrecision;
    private final String collectionLocation;
    private final String acquisitionMethod;
    private final String attributionStatement;
    private final String rightsReference;
    private final Double confidence;
    private final String notes;
    private final UUID createdBy;
    private final Instant createdAt;
    private final Instant updatedAt;

    public enum SourceType {
        INDIVIDUAL,
        INSTITUTION,
        ORGANIZATION,
        PUBLICATION,
        FIELD_COLLECTION
    }

    private ProvenanceRecord(Builder builder) {
        this.id = builder.id;
        this.organizationId = builder.organizationId;
        this.archiveRecordId = builder.archiveRecordId;
        this.mediaAssetId = builder.mediaAssetId;
        this.sourceType = builder.sourceType;
        this.sourceName = builder.sourceName;
        this.collectionDate = builder.collectionDate;
        this.collectionDatePrecision = builder.collectionDatePrecision;
        this.originalCreationDate = builder.originalCreationDate;
        this.creationDatePrecision = builder.creationDatePrecision;
        this.collectionLocation = builder.collectionLocation;
        this.acquisitionMethod = builder.acquisitionMethod;
        this.attributionStatement = builder.attributionStatement;
        this.rightsReference = builder.rightsReference;
        this.confidence = builder.confidence;
        this.notes = builder.notes;
        this.createdBy = builder.createdBy;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getArchiveRecordId() { return archiveRecordId; }
    public UUID getMediaAssetId() { return mediaAssetId; }
    public String getSourceType() { return sourceType; }
    public String getSourceName() { return sourceName; }
    public LocalDate getCollectionDate() { return collectionDate; }
    public String getCollectionDatePrecision() { return collectionDatePrecision; }
    public LocalDate getOriginalCreationDate() { return originalCreationDate; }
    public String getCreationDatePrecision() { return creationDatePrecision; }
    public String getCollectionLocation() { return collectionLocation; }
    public String getAcquisitionMethod() { return acquisitionMethod; }
    public String getAttributionStatement() { return attributionStatement; }
    public String getRightsReference() { return rightsReference; }
    public Double getConfidence() { return confidence; }
    public String getNotes() { return notes; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private UUID organizationId;
        private UUID archiveRecordId;
        private UUID mediaAssetId;
        private String sourceType;
        private String sourceName;
        private LocalDate collectionDate;
        private String collectionDatePrecision = "DAY";
        private LocalDate originalCreationDate;
        private String creationDatePrecision = "DAY";
        private String collectionLocation;
        private String acquisitionMethod = "DONATION";
        private String attributionStatement;
        private String rightsReference;
        private Double confidence;
        private String notes;
        private UUID createdBy;
        private Instant createdAt;
        private Instant updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder organizationId(UUID organizationId) { this.organizationId = organizationId; return this; }
        public Builder archiveRecordId(UUID archiveRecordId) { this.archiveRecordId = archiveRecordId; return this; }
        public Builder mediaAssetId(UUID mediaAssetId) { this.mediaAssetId = mediaAssetId; return this; }
        public Builder sourceType(String sourceType) { this.sourceType = sourceType; return this; }
        public Builder sourceName(String sourceName) { this.sourceName = sourceName; return this; }
        public Builder collectionDate(LocalDate collectionDate) { this.collectionDate = collectionDate; return this; }
        public Builder collectionDatePrecision(String collectionDatePrecision) { this.collectionDatePrecision = collectionDatePrecision; return this; }
        public Builder originalCreationDate(LocalDate originalCreationDate) { this.originalCreationDate = originalCreationDate; return this; }
        public Builder creationDatePrecision(String creationDatePrecision) { this.creationDatePrecision = creationDatePrecision; return this; }
        public Builder collectionLocation(String collectionLocation) { this.collectionLocation = collectionLocation; return this; }
        public Builder acquisitionMethod(String acquisitionMethod) { this.acquisitionMethod = acquisitionMethod; return this; }
        public Builder attributionStatement(String attributionStatement) { this.attributionStatement = attributionStatement; return this; }
        public Builder rightsReference(String rightsReference) { this.rightsReference = rightsReference; return this; }
        public Builder confidence(Double confidence) { this.confidence = confidence; return this; }
        public Builder notes(String notes) { this.notes = notes; return this; }
        public Builder createdBy(UUID createdBy) { this.createdBy = createdBy; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(Instant updatedAt) { this.updatedAt = updatedAt; return this; }

        public ProvenanceRecord build() { return new ProvenanceRecord(this); }
    }
}
