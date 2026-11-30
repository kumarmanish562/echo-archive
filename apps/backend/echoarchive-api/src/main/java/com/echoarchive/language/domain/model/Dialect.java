package com.echoarchive.language.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Dialect domain model (regional language variation)
 */
public class Dialect {
    private final UUID id;
    private final UUID languageId;
    private final String name;
    private final String region;
    private final String description;
    private final String communityName;
    private final boolean active;
    private final Instant createdAt;
    private final Instant updatedAt;

    private Dialect(Builder builder) {
        this.id = builder.id;
        this.languageId = builder.languageId;
        this.name = builder.name;
        this.region = builder.region;
        this.description = builder.description;
        this.communityName = builder.communityName;
        this.active = builder.active;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getLanguageId() {
        return languageId;
    }

    public String getName() {
        return name;
    }

    public String getRegion() {
        return region;
    }

    public String getDescription() {
        return description;
    }

    public String getCommunityName() {
        return communityName;
    }

    public boolean isActive() {
        return active;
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
        private UUID languageId;
        private String name;
        private String region;
        private String description;
        private String communityName;
        private boolean active = true;
        private Instant createdAt;
        private Instant updatedAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder languageId(UUID languageId) {
            this.languageId = languageId;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder region(String region) {
            this.region = region;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder communityName(String communityName) {
            this.communityName = communityName;
            return this;
        }

        public Builder active(boolean active) {
            this.active = active;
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

        public Dialect build() {
            return new Dialect(this);
        }
    }
}
