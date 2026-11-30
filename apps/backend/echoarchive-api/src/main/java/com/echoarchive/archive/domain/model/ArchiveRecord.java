package com.echoarchive.archive.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Archive record domain model for cultural materials
 */
public class ArchiveRecord {
    private final UUID id;
    private final UUID organizationId;
    private final UUID collectionId;
    private final String title;
    private final String slug;
    private final String description;
    private final UUID categoryId;
    private final UUID primaryLanguageId;
    private final UUID historicalPeriodId;
    private final String region;
    private final String creator;
    private final UUID contributorId;
    private final Visibility visibility;
    private final Status status;
    private final UUID createdById;
    private final UUID updatedById;
    private final int versionNumber;
    private final Instant createdAt;
    private final Instant updatedAt;

    public enum Visibility {
        PUBLIC,
        ORGANIZATION,
        RESTRICTED
    }

    public enum Status {
        DRAFT,
        SUBMITTED,
        IN_REVIEW,
        PUBLISHED,
        REJECTED,
        ARCHIVED
    }

    private ArchiveRecord(Builder builder) {
        this.id = builder.id;
        this.organizationId = builder.organizationId;
        this.collectionId = builder.collectionId;
        this.title = builder.title;
        this.slug = builder.slug;
        this.description = builder.description;
        this.categoryId = builder.categoryId;
        this.primaryLanguageId = builder.primaryLanguageId;
        this.historicalPeriodId = builder.historicalPeriodId;
        this.region = builder.region;
        this.creator = builder.creator;
        this.contributorId = builder.contributorId;
        this.visibility = builder.visibility;
        this.status = builder.status;
        this.createdById = builder.createdById;
        this.updatedById = builder.updatedById;
        this.versionNumber = builder.versionNumber;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrganizationId() {
        return organizationId;
    }

    public UUID getCollectionId() {
        return collectionId;
    }

    public String getTitle() {
        return title;
    }

    public String getSlug() {
        return slug;
    }

    public String getDescription() {
        return description;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public UUID getPrimaryLanguageId() {
        return primaryLanguageId;
    }

    public UUID getHistoricalPeriodId() {
        return historicalPeriodId;
    }

    public String getRegion() {
        return region;
    }

    public String getCreator() {
        return creator;
    }

    public UUID getContributorId() {
        return contributorId;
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

    public int getVersionNumber() {
        return versionNumber;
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
        private UUID collectionId;
        private String title;
        private String slug;
        private String description;
        private UUID categoryId;
        private UUID primaryLanguageId;
        private UUID historicalPeriodId;
        private String region;
        private String creator;
        private UUID contributorId;
        private Visibility visibility = Visibility.ORGANIZATION;
        private Status status = Status.DRAFT;
        private UUID createdById;
        private UUID updatedById;
        private int versionNumber = 1;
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

        public Builder collectionId(UUID collectionId) {
            this.collectionId = collectionId;
            return this;
        }

        public Builder title(String title) {
            this.title = title;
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

        public Builder categoryId(UUID categoryId) {
            this.categoryId = categoryId;
            return this;
        }

        public Builder primaryLanguageId(UUID primaryLanguageId) {
            this.primaryLanguageId = primaryLanguageId;
            return this;
        }

        public Builder historicalPeriodId(UUID historicalPeriodId) {
            this.historicalPeriodId = historicalPeriodId;
            return this;
        }

        public Builder region(String region) {
            this.region = region;
            return this;
        }

        public Builder creator(String creator) {
            this.creator = creator;
            return this;
        }

        public Builder contributorId(UUID contributorId) {
            this.contributorId = contributorId;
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

        public Builder versionNumber(int versionNumber) {
            this.versionNumber = versionNumber;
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

        public ArchiveRecord build() {
            return new ArchiveRecord(this);
        }
    }
}