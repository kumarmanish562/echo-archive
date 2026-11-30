package com.echoarchive.terminology.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Terminology entry domain model
 */
public class TerminologyEntry {
    private final UUID id;
    private final UUID organizationId;
    private final String canonicalTerm;
    private final UUID languageId;
    private final UUID dialectId;
    private final String transliteration;
    private final String definition;
    private final String culturalContext;
    private final String usageNotes;
    private final TerminologyStatus status;
    private final UUID createdBy;
    private final Instant createdAt;

    public enum TerminologyStatus {
        DRAFT,
        REVIEWING,
        APPROVED,
        PENDING_VERIFICATION,
        REJECTED
    }

    private TerminologyEntry(Builder builder) {
        this.id = builder.id;
        this.organizationId = builder.organizationId;
        this.canonicalTerm = builder.canonicalTerm;
        this.languageId = builder.languageId;
        this.dialectId = builder.dialectId;
        this.transliteration = builder.transliteration;
        this.definition = builder.definition;
        this.culturalContext = builder.culturalContext;
        this.usageNotes = builder.usageNotes;
        this.status = builder.status;
        this.createdBy = builder.createdBy;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrganizationId() {
        return organizationId;
    }

    public String getCanonicalTerm() {
        return canonicalTerm;
    }

    public UUID getLanguageId() {
        return languageId;
    }

    public UUID getDialectId() {
        return dialectId;
    }

    public String getTransliteration() {
        return transliteration;
    }

    public String getDefinition() {
        return definition;
    }

    public String getCulturalContext() {
        return culturalContext;
    }

    public String getUsageNotes() {
        return usageNotes;
    }

    public TerminologyStatus getStatus() {
        return status;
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
        private UUID organizationId;
        private String canonicalTerm;
        private UUID languageId;
        private UUID dialectId;
        private String transliteration;
        private String definition;
        private String culturalContext;
        private String usageNotes;
        private TerminologyStatus status = TerminologyStatus.DRAFT;
        private UUID createdBy;
        private Instant createdAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder organizationId(UUID organizationId) {
            this.organizationId = organizationId;
            return this;
        }

        public Builder canonicalTerm(String canonicalTerm) {
            this.canonicalTerm = canonicalTerm;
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

        public Builder transliteration(String transliteration) {
            this.transliteration = transliteration;
            return this;
        }

        public Builder definition(String definition) {
            this.definition = definition;
            return this;
        }

        public Builder culturalContext(String culturalContext) {
            this.culturalContext = culturalContext;
            return this;
        }

        public Builder usageNotes(String usageNotes) {
            this.usageNotes = usageNotes;
            return this;
        }

        public Builder status(TerminologyStatus status) {
            this.status = status;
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

        public TerminologyEntry build() {
            return new TerminologyEntry(this);
        }
    }
}
