package com.echoarchive.terminology.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Terminology variant domain model
 */
public class TerminologyVariant {
    private final UUID id;
    private final UUID terminologyEntryId;
    private final String variantText;
    private final UUID languageId;
    private final TerminologyVariantType variantType;
    private final Instant createdAt;

    public enum TerminologyVariantType {
        ALTERNATIVE_SPELLING,
        REGIONAL_PRONUNCIATION,
        RELATED_LANGUAGE,
        HISTORICAL_SPELLING
    }

    private TerminologyVariant(Builder builder) {
        this.id = builder.id;
        this.terminologyEntryId = builder.terminologyEntryId;
        this.variantText = builder.variantText;
        this.languageId = builder.languageId;
        this.variantType = builder.variantType;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTerminologyEntryId() {
        return terminologyEntryId;
    }

    public String getVariantText() {
        return variantText;
    }

    public UUID getLanguageId() {
        return languageId;
    }

    public TerminologyVariantType getVariantType() {
        return variantType;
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
        private String variantText;
        private UUID languageId;
        private TerminologyVariantType variantType;
        private Instant createdAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder terminologyEntryId(UUID terminologyEntryId) {
            this.terminologyEntryId = terminologyEntryId;
            return this;
        }

        public Builder variantText(String variantText) {
            this.variantText = variantText;
            return this;
        }

        public Builder languageId(UUID languageId) {
            this.languageId = languageId;
            return this;
        }

        public Builder variantType(TerminologyVariantType variantType) {
            this.variantType = variantType;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public TerminologyVariant build() {
            return new TerminologyVariant(this);
        }
    }
}
