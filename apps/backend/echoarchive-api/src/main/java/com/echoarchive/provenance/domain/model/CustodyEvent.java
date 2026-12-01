package com.echoarchive.provenance.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Custody event domain model for chain of custody tracking
 */
public class CustodyEvent {
    private final UUID id;
    private final UUID organizationId;
    private final UUID archiveRecordId;
    private final UUID mediaAssetId;
    private final String eventType;
    private final String description;
    private final UUID actorId;
    private final Instant occurredAt;
    private final Instant recordedAt;
    private final String location;
    private final String sourceReference;
    private final String previousEventHash;
    private final String eventHash;
    private final String hashAlgorithm;
    private final String canonicalizationVersion;
    private final Instant createdAt;

    public enum EventType {
        CREATED,
        COLLECTED,
        ACQUIRED,
        TRANSFERRED,
        DIGITIZED,
        UPLOADED,
        STORED,
        DERIVED,
        INSPECTED,
        RESTORED,
        EXPORTED,
        CORRECTED
    }

    private CustodyEvent(Builder builder) {
        this.id = builder.id;
        this.organizationId = builder.organizationId;
        this.archiveRecordId = builder.archiveRecordId;
        this.mediaAssetId = builder.mediaAssetId;
        this.eventType = builder.eventType;
        this.description = builder.description;
        this.actorId = builder.actorId;
        this.occurredAt = builder.occurredAt;
        this.recordedAt = builder.recordedAt;
        this.location = builder.location;
        this.sourceReference = builder.sourceReference;
        this.previousEventHash = builder.previousEventHash;
        this.eventHash = builder.eventHash;
        this.hashAlgorithm = builder.hashAlgorithm;
        this.canonicalizationVersion = builder.canonicalizationVersion;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getArchiveRecordId() { return archiveRecordId; }
    public UUID getMediaAssetId() { return mediaAssetId; }
    public String getEventType() { return eventType; }
    public String getDescription() { return description; }
    public UUID getActorId() { return actorId; }
    public Instant getOccurredAt() { return occurredAt; }
    public Instant getRecordedAt() { return recordedAt; }
    public String getLocation() { return location; }
    public String getSourceReference() { return sourceReference; }
    public String getPreviousEventHash() { return previousEventHash; }
    public String getEventHash() { return eventHash; }
    public String getHashAlgorithm() { return hashAlgorithm; }
    public String getCanonicalizationVersion() { return canonicalizationVersion; }
    public Instant getCreatedAt() { return createdAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private UUID organizationId;
        private UUID archiveRecordId;
        private UUID mediaAssetId;
        private String eventType;
        private String description;
        private UUID actorId;
        private Instant occurredAt;
        private Instant recordedAt;
        private String location;
        private String sourceReference;
        private String previousEventHash;
        private String eventHash;
        private String hashAlgorithm = "SHA-256";
        private String canonicalizationVersion = "1.0";
        private Instant createdAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder organizationId(UUID organizationId) { this.organizationId = organizationId; return this; }
        public Builder archiveRecordId(UUID archiveRecordId) { this.archiveRecordId = archiveRecordId; return this; }
        public Builder mediaAssetId(UUID mediaAssetId) { this.mediaAssetId = mediaAssetId; return this; }
        public Builder eventType(String eventType) { this.eventType = eventType; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder actorId(UUID actorId) { this.actorId = actorId; return this; }
        public Builder occurredAt(Instant occurredAt) { this.occurredAt = occurredAt; return this; }
        public Builder recordedAt(Instant recordedAt) { this.recordedAt = recordedAt; return this; }
        public Builder location(String location) { this.location = location; return this; }
        public Builder sourceReference(String sourceReference) { this.sourceReference = sourceReference; return this; }
        public Builder previousEventHash(String previousEventHash) { this.previousEventHash = previousEventHash; return this; }
        public Builder eventHash(String eventHash) { this.eventHash = eventHash; return this; }
        public Builder hashAlgorithm(String hashAlgorithm) { this.hashAlgorithm = hashAlgorithm; return this; }
        public Builder canonicalizationVersion(String canonicalizationVersion) { this.canonicalizationVersion = canonicalizationVersion; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public CustodyEvent build() { return new CustodyEvent(this); }
    }
}
