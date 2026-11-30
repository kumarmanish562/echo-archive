package com.echoarchive.organization.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Organization domain model for cultural heritage groups
 */
public class Organization {
    private final UUID id;
    private final String name;
    private final String slug;
    private final String description;
    private final Status status;
    private final UUID createdById;
    private final Instant createdAt;
    private final Instant updatedAt;

    public enum Status {
        ACTIVE,
        SUSPENDED,
        DELETED
    }

    private Organization(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.slug = builder.slug;
        this.description = builder.description;
        this.status = builder.status;
        this.createdById = builder.createdById;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSlug() {
        return slug;
    }

    public String getDescription() {
        return description;
    }

    public Status getStatus() {
        return status;
    }

    public UUID getCreatedById() {
        return createdById;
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
        private String name;
        private String slug;
        private String description;
        private Status status = Status.ACTIVE;
        private UUID createdById;
        private Instant createdAt;
        private Instant updatedAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder slug(String slug) {
            this.slug = slug;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder status(Status status) {
            this.status = status;
            return this;
        }

        public Builder createdById(UUID createdById) {
            this.createdById = createdById;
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

        public Organization build() {
            return new Organization(this);
        }
    }
}