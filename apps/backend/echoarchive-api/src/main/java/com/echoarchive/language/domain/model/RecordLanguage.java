package com.echoarchive.language.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Record language metadata
 */
public class RecordLanguage {
    private final UUID id;
    private final UUID archiveRecordId;
    private final UUID languageId;
    private final UUID dialectId;
    private final boolean isOriginal;
    private final Instant createdAt;

    private RecordLanguage(Builder builder) {
        this.id = builder.id;
        this.archiveRecordId = builder.archiveRecordId;
        this.languageId = builder.languageId;
        this.dialectId = builder.dialectId;
        this.isOriginal = builder.isOriginal;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getArchiveRecordId() {
        return archiveRecordId;
    }

    public UUID getLanguageId() {
        return languageId;
    }

    public UUID getDialectId() {
        return dialectId;
    }

    public boolean isOriginal() {
        return isOriginal;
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
        private UUID languageId;
        private UUID dialectId;
        private boolean isOriginal = true;
        private Instant createdAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder archiveRecordId(UUID archiveRecordId) {
            this.archiveRecordId = archiveRecordId;
            return this;
        }

        public Builder languageId(UUID languageId) {
            this.languageId = languageId;
            return this;
        }

        public Builder dialectId(UUID dialectId) {
            this.dialectId = dialectId;
            return this;
        }

        public Builder isOriginal(boolean isOriginal) {
            this.isOriginal = isOriginal;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public RecordLanguage build() {
            return new RecordLanguage(this);
        }
    }
}
