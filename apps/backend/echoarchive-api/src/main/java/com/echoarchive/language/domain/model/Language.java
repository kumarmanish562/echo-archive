package com.echoarchive.language.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Language domain model
 */
public class Language {
    private final UUID id;
    private final String code;
    private final String name;
    private final String nativeName;
    private final String family;
    private final boolean active;
    private final boolean rightToLeft;
    private final Instant createdAt;
    private final Instant updatedAt;

    private Language(Builder builder) {
        this.id = builder.id;
        this.code = builder.code;
        this.name = builder.name;
        this.nativeName = builder.nativeName;
        this.family = builder.family;
        this.active = builder.active;
        this.rightToLeft = builder.rightToLeft;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getNativeName() {
        return nativeName;
    }

    public String getFamily() {
        return family;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isRightToLeft() {
        return rightToLeft;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private String code;
        private String name;
        private String nativeName;
        private String family = "Indo-European";
        private boolean active = true;
        private boolean rightToLeft = false;
        private Instant createdAt;
        private Instant updatedAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder code(String code) {
            this.code = code;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder nativeName(String nativeName) {
            this.nativeName = nativeName;
            return this;
        }

        public Builder family(String family) {
            this.family = family;
            return this;
        }

        public Builder active(boolean active) {
            this.active = active;
            return this;
        }

        public Builder rightToLeft(boolean rightToLeft) {
            this.rightToLeft = rightToLeft;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder updatedAt(Instant updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public Language build() {
            return new Language(this);
        }
    }
}
