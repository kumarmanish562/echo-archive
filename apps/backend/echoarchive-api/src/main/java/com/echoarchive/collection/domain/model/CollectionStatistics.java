package com.echoarchive.collection.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Collection statistics
 */
public class CollectionStatistics {
    private final UUID collectionId;
    private final int totalRecords;
    private final int publishedRecords;
    private final int draftRecords;
    private final int lastRecordCreatedAt;
    private final Instant lastRecordCreatedAtInstant;

    private CollectionStatistics(Builder builder) {
        this.collectionId = builder.collectionId;
        this.totalRecords = builder.totalRecords;
        this.publishedRecords = builder.publishedRecords;
        this.draftRecords = builder.draftRecords;
        this.lastRecordCreatedAt = builder.lastRecordCreatedAt;
        this.lastRecordCreatedAtInstant = builder.lastRecordCreatedAtInstant;
    }

    public UUID getCollectionId() {
        return collectionId;
    }

    public int getTotalRecords() {
        return totalRecords;
    }

    public int getPublishedRecords() {
        return publishedRecords;
    }

    public int getDraftRecords() {
        return draftRecords;
    }

    public int getLastRecordCreatedAt() {
        return lastRecordCreatedAt;
    }

    public Instant getLastRecordCreatedAtInstant() {
        return lastRecordCreatedAtInstant;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID collectionId;
        private int totalRecords;
        private int publishedRecords;
        private int draftRecords;
        private int lastRecordCreatedAt;
        private Instant lastRecordCreatedAtInstant;

        public Builder collectionId(UUID collectionId) {
            this.collectionId = collectionId;
            return this;
        }

        public Builder totalRecords(int totalRecords) {
            this.totalRecords = totalRecords;
            return this;
        }

        public Builder publishedRecords(int publishedRecords) {
            this.publishedRecords = publishedRecords;
            return this;
        }

        public Builder draftRecords(int draftRecords) {
            this.draftRecords = draftRecords;
            return this;
        }

        public Builder lastRecordCreatedAt(int lastRecordCreatedAt) {
            this.lastRecordCreatedAt = lastRecordCreatedAt;
            return this;
        }

        public Builder lastRecordCreatedAtInstant(Instant lastRecordCreatedAtInstant) {
            this.lastRecordCreatedAtInstant = lastRecordCreatedAtInstant;
            return this;
        }

        public CollectionStatistics build() {
            return new CollectionStatistics(this);
        }
    }
}