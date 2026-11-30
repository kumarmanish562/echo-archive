package com.echoarchive.collection.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Collection domain model for organizing archive materials
 */
public class Collection {
    private final UUID id;
    private final UUID organizationId;
    private final String name;
    private final String slug;
    private final String description;
    private final UUID coverAssetId;
    private final Visibility visibility;
    private final Status status;
    private final UUID createdById;
    private final UUID updatedById;
    private final Instant createdAt;
    private final Instant updatedAt;

    public enum Visibility {
        PUBLIC,
        ORGANIZATION,
        RESTRICTED
    }

    public enum Status {
        DRAFT,
        ACTIVE,
        ARCHIVED,
        DELETED
    }

    private Collection(Builder builder) {
        this.id = builder.id;
        this.organizationId = builder.organizationId;
        this.name = builder.name;
        this.slug = builder.slug;
        this.description = builder.description;
        this.coverAssetId = builder.coverAssetId;
        this.visibility = builder.visibility;
        this.status = builder.status;
        this.createdById = builder.createdById;
        this.updatedById = builder.updatedById;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrganizationId() {
        return organizationId;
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

    public UUID getCoverAssetId() {
        return coverAssetId;
    }

    public Visibility getVisibility() {
        return visibility;
    }

    public Status getStatus() {
        return status;
    }

    public UUID getCreatedById() {
        return createdById;
    }

    public UUID getUpdatedById() {
        return updatedById;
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
        private UUID organizationId;
        private String name;
        private String slug;
        private String description;
        private UUID coverAssetId;
        private Visibility visibility = Visibility.ORGANIZATION;
        private Status status = Status.DRAFT;
        private UUID createdById;
        private UUID updatedById;
        private Instant createdAt;
        private Instant updatedAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder organizationId(UUID organizationId) {
            this.organizationId = organizationId;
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

        public Builder coverAssetId(UUID coverAssetId) {
            this.coverAssetId = coverAssetId;
            return this;
        }

        public Builder visibility(Visibility visibility) {
            this.visibility = visibility;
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

        public Builder updatedById(UUID updatedById) {
            this.updatedById = updatedById;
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

        public Collection build() {
            return new Collection(this);
        }
    }
}