package com.echoarchive.provenance.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Provenance relationship between records and parties
 */
public class ProvenanceRelationship {
    private final UUID id;
    private final UUID provenanceRecordId;
    private final UUID relatedRecordId;
    private final String relationshipType;
    private final String relationshipDescription;
    private final UUID linkedBy;
    private final Instant linkedAt;

    public enum RelationshipType {
        CONTRIBUTED,
        REVIEWED,
        TRANSLATED,
        TRANSCRIBED,
        COLLECTED,
        AUTHORED,
        PUBLISHED
    }

    private ProvenanceRelationship(Builder builder) {
        this.id = builder.id;
        this.provenanceRecordId = builder.provenanceRecordId;
        this.relatedRecordId = builder.relatedRecordId;
        this.relationshipType = builder.relationshipType;
        this.relationshipDescription = builder.relationshipDescription;
        this.linkedBy = builder.linkedBy;
        this.linkedAt = builder.linkedAt;
    }

    public UUID getId() { return id; }
    public UUID getProvenanceRecordId() { return provenanceRecordId; }
    public UUID getRelatedRecordId() { return relatedRecordId; }
    public String getRelationshipType() { return relationshipType; }
    public String getRelationshipDescription() { return relationshipDescription; }
    public UUID getLinkedBy() { return linkedBy; }
    public Instant getLinkedAt() { return linkedAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private UUID provenanceRecordId;
        private UUID relatedRecordId;
        private String relationshipType;
        private String relationshipDescription;
        private UUID linkedBy;
        private Instant linkedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder provenanceRecordId(UUID provenanceRecordId) { this.provenanceRecordId = provenanceRecordId; return this; }
        public Builder relatedRecordId(UUID relatedRecordId) { this.relatedRecordId = relatedRecordId; return this; }
        public Builder relationshipType(String relationshipType) { this.relationshipType = relationshipType; return this; }
        public Builder relationshipDescription(String relationshipDescription) { this.relationshipDescription = relationshipDescription; return this; }
        public Builder linkedBy(UUID linkedBy) { this.linkedBy = linkedBy; return this; }
        public Builder linkedAt(Instant linkedAt) { this.linkedAt = linkedAt; return this; }

        public ProvenanceRelationship build() { return new ProvenanceRelationship(this); }
    }
}
