package com.echoarchive.provenance.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Provenance party (contributor, reviewer, etc.)
 */
public class ProvenanceParty {
    private final UUID id;
    private final UUID provenanceRecordId;
    private final UUID partyId;
    private final String partyType;
    private final String role;
    private final String attributionName;
    private final UUID createdBy;
    private final Instant createdAt;

    public enum PartyType {
        INDIVIDUAL,
        ORGANIZATION,
        INSTITUTION
    }

    private ProvenanceParty(Builder builder) {
        this.id = builder.id;
        this.provenanceRecordId = builder.provenanceRecordId;
        this.partyId = builder.partyId;
        this.partyType = builder.partyType;
        this.role = builder.role;
        this.attributionName = builder.attributionName;
        this.createdBy = builder.createdBy;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() { return id; }
    public UUID getProvenanceRecordId() { return provenanceRecordId; }
    public UUID getPartyId() { return partyId; }
    public String getPartyType() { return partyType; }
    public String getRole() { return role; }
    public String getAttributionName() { return attributionName; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private UUID provenanceRecordId;
        private UUID partyId;
        private String partyType = PartyType.INDIVIDUAL.name();
        private String role;
        private String attributionName;
        private UUID createdBy;
        private Instant createdAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder provenanceRecordId(UUID provenanceRecordId) { this.provenanceRecordId = provenanceRecordId; return this; }
        public Builder partyId(UUID partyId) { this.partyId = partyId; return this; }
        public Builder partyType(String partyType) { this.partyType = partyType; return this; }
        public Builder role(String role) { this.role = role; return this; }
        public Builder attributionName(String attributionName) { this.attributionName = attributionName; return this; }
        public Builder createdBy(UUID createdBy) { this.createdBy = createdBy; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public ProvenanceParty build() { return new ProvenanceParty(this); }
    }
}
