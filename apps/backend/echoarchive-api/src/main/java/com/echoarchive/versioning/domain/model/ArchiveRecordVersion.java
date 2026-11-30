package com.echoarchive.versioning.domain.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Archive record version for revision history
 */
public class ArchiveRecordVersion {
    private final UUID id;
    private final UUID archiveRecordId;
    private final int versionNumber;
    private final Map<String, Object> snapshot;
    private final String changeSummary;
    private final UUID changedById;
    private final Instant createdAt;

    private ArchiveRecordVersion(Builder builder) {
        this.id = builder.id;
        this.archiveRecordId = builder.archiveRecordId;
        this.versionNumber = builder.versionNumber;
        this.snapshot = builder.snapshot;
        this.changeSummary = builder.changeSummary;
        this.changedById = builder.changedById;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getArchiveRecordId() {
        return archiveRecordId;
    }

    public int getVersionNumber() {
        return versionNumber;
    }

    public Map<String, Object> getSnapshot() {
        return snapshot;
    }

    public String getChangeSummary() {
        return changeSummary;
    }

    public UUID getChangedById() {
        return changedById;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID archiveRecordId;
        private int versionNumber;
        private Map<String, Object> snapshot;
        private String changeSummary;
        private UUID changedById;
        private Instant createdAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder archiveRecordId(UUID archiveRecordId) {
            this.archiveRecordId = archiveRecordId;
            return this;
        }

        public Builder versionNumber(int versionNumber) {
            this.versionNumber = versionNumber;
            return this;
        }

        public Builder snapshot(Map<String, Object> snapshot) {
            this.snapshot = snapshot;
            return this;
        }

        public Builder changeSummary(String changeSummary) {
            this.changeSummary = changeSummary;
            return this;
        }

        public Builder changedById(UUID changedById) {
            this.changedById = changedById;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public ArchiveRecordVersion build() {
            return new ArchiveRecordVersion(this);
        }
    }
}