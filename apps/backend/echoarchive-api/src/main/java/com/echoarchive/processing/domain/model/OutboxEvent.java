package com.echoarchive.processing.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Outbox event for reliable event delivery
 */
public class OutboxEvent {
    private final UUID id;
    private final String eventType;
    private final String payload;
    private final String routingKey;
    private final Instant createdAt;
    private final Instant publishedAt;
    private final boolean published;

    private OutboxEvent(Builder builder) {
        this.id = builder.id;
        this.eventType = builder.eventType;
        this.payload = builder.payload;
        this.routingKey = builder.routingKey;
        this.createdAt = builder.createdAt;
        this.publishedAt = builder.publishedAt;
        this.published = builder.published;
    }

    public UUID getId() {
        return id;
    }

    public String getEventType() {
        return eventType;
    }

    public String getPayload() {
        return payload;
    }

    public String getRoutingKey() {
        return routingKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public boolean isPublished() {
        return published;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private String eventType;
        private String payload;
        private String routingKey;
        private Instant createdAt;
        private Instant publishedAt;
        private boolean published;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder eventType(String eventType) {
            this.eventType = eventType;
            return this;
        }

        public Builder payload(String payload) {
            this.payload = payload;
            return this;
        }

        public Builder routingKey(String routingKey) {
            this.routingKey = routingKey;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder publishedAt(Instant publishedAt) {
            this.publishedAt = publishedAt;
            return this;
        }

        public Builder published(boolean published) {
            this.published = published;
            return this;
        }

        public OutboxEvent build() {
            return new OutboxEvent(this);
        }
    }
}
