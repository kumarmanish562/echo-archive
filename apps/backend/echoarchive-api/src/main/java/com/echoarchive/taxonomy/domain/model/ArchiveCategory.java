package com.echoarchive.taxonomy.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Archive category taxonomy
 */
public class ArchiveCategory {
    private final UUID id;
    private final String code;
    private final String name;
    private final String description;
    private final boolean active;
    private final int sortOrder;
    private final Instant createdAt;

    private ArchiveCategory(Builder builder) {
        this.id = builder.id;
        this.code = builder.code;
        this.name = builder.name;
        this.description = builder.description;
        this.active = builder.active;
        this.sortOrder = builder.sortOrder;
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

    public String getDescription() {
        return description;
    }

    public boolean isActive() {
        return active;
    }

    public int getSortOrder() {
        return sortOrder;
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
        private String description;
        private boolean active = true;
        private int sortOrder;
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

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder active(boolean active) {
            this.active = active;
            return this;
        }

        public Builder sortOrder(int sortOrder) {
            this.sortOrder = sortOrder;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public ArchiveCategory build() {
            return new ArchiveCategory(this);
        }
    }
}