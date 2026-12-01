package com.echoarchive.evidence.domain.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Evidence domain model
 */
public class Evidence {
    private final UUID id;
    private final UUID organizationId;
    private final UUID archiveRecordId;
    private final String evidenceType;
    private final String title;
    private final String description;
    private final UUID mediaAssetId;
    private final String externalSourceUrl;
    private final String publisher;
    private final String author;
    private final LocalDate publicationDate;
    private final String referenceIdentifier;
    private final String accessDate;
    private final EvidenceStatus evidenceStatus;
    private final UUID submittedBy;
    private final Instant submittedAt;

    public enum EvidenceType {
        PRIMARY_SOURCE,
        SECONDARY_SOURCE,
        ORAL_TESTIMONY,
        COMMUNITY_TESTIMONY,
        INSTITUTIONAL_RECORD,
        PHYSICAL_ARTIFACT,
        DIGITAL_RECORD,
        OTHER
    }

    public enum EvidenceStatus {
        SUBMITTED,
        REVIEWING,
        APPROVED,
        REJECTED,
        WITHDRAWN
    }

    private Evidence(Builder builder) {
        this.id = builder.id;
        this.organizationId = builder.organizationId;
        this.archiveRecordId = builder.archiveRecordId;
        this.evidenceType = builder.evidenceType;
        this.title = builder.title;
        this.description = builder.description;
        this.mediaAssetId = builder.mediaAssetId;
        this.externalSourceUrl = builder.externalSourceUrl;
        this.publisher = builder.publisher;
        this.author = builder.author;
        this.publicationDate = builder.publicationDate;
        this.referenceIdentifier = builder.referenceIdentifier;
        this.accessDate = builder.accessDate;
        this.evidenceStatus = builder.evidenceStatus;
        this.submittedBy = builder.submittedBy;
        this.submittedAt = builder.submittedAt;
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getArchiveRecordId() { return archiveRecordId; }
    public String getEvidenceType() { return evidenceType; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public UUID getMediaAssetId() { return mediaAssetId; }
    public String getExternalSourceUrl() { return externalSourceUrl; }
    public String getPublisher() { return publisher; }
    public String getAuthor() { return author; }
    public LocalDate getPublicationDate() { return publicationDate; }
    public String getReferenceIdentifier() { return referenceIdentifier; }
    public String getAccessDate() { return accessDate; }
    public EvidenceStatus getEvidenceStatus() { return evidenceStatus; }
    public UUID getSubmittedBy() { return submittedBy; }
    public Instant getSubmittedAt() { return submittedAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private UUID organizationId;
        private UUID archiveRecordId;
        private String evidenceType;
        private String title;
        private String description;
        private UUID mediaAssetId;
        private String externalSourceUrl;
        private String publisher;
        private String author;
        private LocalDate publicationDate;
        private String referenceIdentifier;
        private String accessDate;
        private EvidenceStatus evidenceStatus = EvidenceStatus.SUBMITTED;
        private UUID submittedBy;
        private Instant submittedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder organizationId(UUID organizationId) { this.organizationId = organizationId; return this; }
        public Builder archiveRecordId(UUID archiveRecordId) { this.archiveRecordId = archiveRecordId; return this; }
        public Builder evidenceType(String evidenceType) { this.evidenceType = evidenceType; return this; }
        public Builder title(String title) { this.title = title; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder mediaAssetId(UUID mediaAssetId) { this.mediaAssetId = mediaAssetId; return this; }
        public Builder externalSourceUrl(String externalSourceUrl) { this.externalSourceUrl = externalSourceUrl; return this; }
        public Builder publisher(String publisher) { this.publisher = publisher; return this; }
        public Builder author(String author) { this.author = author; return this; }
        public Builder publicationDate(LocalDate publicationDate) { this.publicationDate = publicationDate; return this; }
        public Builder referenceIdentifier(String referenceIdentifier) { this.referenceIdentifier = referenceIdentifier; return this; }
        public Builder accessDate(String accessDate) { this.accessDate = accessDate; return this; }
        public Builder evidenceStatus(EvidenceStatus evidenceStatus) { this.evidenceStatus = evidenceStatus; return this; }
        public Builder submittedBy(UUID submittedBy) { this.submittedBy = submittedBy; return this; }
        public Builder submittedAt(Instant submittedAt) { this.submittedAt = submittedAt; return this; }

        public Evidence build() { return new Evidence(this); }
    }
}
