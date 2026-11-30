package com.echoarchive.terminology.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Terminology-record link domain model
 */
public class TerminologyRecordLink {
    private final UUID id;
    private final UUID terminologyEntryId;
    private final UUID archiveRecordId;
    private final UUID createdBy;
    private final Instant createdAt;

    private TerminologyRecordLink(Builder builder) {
        this.id = builder.id;
        this.terminologyEntryId = builder.terminologyEntryId;
        this.archiveRecordId = builder.archiveRecordId;
        this.createdBy = builder.createdBy;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTerminologyEntryId() {
        return terminologyEntryId;
    }

    public UUID getArchiveRecordId() {
        return archiveRecordId;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID terminologyEntryId;
        private UUID archiveRecordId;
        private UUID createdBy;
        private Instant createdAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder terminologyEntryId(UUID terminologyEntryId) {
            this.terminologyEntryId = terminologyEntryId;
            return this;
        }

        public Builder archiveRecordId(UUID archiveRecordId) {
            this.archiveRecordId = archiveRecordId;
            return this;
        }

        public Builder createdBy(UUID createdBy) {
            this.createdBy = createdBy;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public TerminologyRecordLink build() {
            return new TerminologyRecordLink(this);
        }
    }
}
