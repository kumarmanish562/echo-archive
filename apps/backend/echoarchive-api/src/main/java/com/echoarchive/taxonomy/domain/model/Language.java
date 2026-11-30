package com.echoarchive.taxonomy.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Language reference
 */
public class Language {
    private final UUID id;
    private final String code;
    private final String name;
    private final String nativeName;
    private final String description;
    private final boolean active;
    private final String script;
    private final String region;
    private final Instant createdAt;

    private Language(Builder builder) {
        this.id = builder.id;
        this.code = builder.code;
        this.name = builder.name;
        this.nativeName = builder.nativeName;
        this.description = builder.description;
        this.active = builder.active;
        this.script = builder.script;
        this.region = builder.region;
        this.createdAt = builder.createdAt;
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

    public String getDescription() {
        return description;
    }

    public boolean isActive() {
        return active;
    }

    public String getScript() {
        return script;
    }

    public String getRegion() {
        return region;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private String code;
        private String name;
        private String nativeName;
        private String description;
        private boolean active = true;
        private String script;
        private String region;
        private Instant createdAt;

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

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder active(boolean active) {
            this.active = active;
            return this;
        }

        public Builder script(String script) {
            this.script = script;
            return this;
        }

        public Builder region(String region) {
            this.region = region;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Language build() {
            return new Language(this);
        }
    }
}