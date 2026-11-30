package com.echoarchive.processing.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Idempotency tracking for processed messages
 */
public class ProcessedMessage {
    private final UUID id;
    private final String eventId;
    private final String consumerName;
    private final Instant processedAt;

    private ProcessedMessage(Builder builder) {
        this.id = builder.id;
        this.eventId = builder.eventId;
        this.consumerName = builder.consumerName;
        this.processedAt = builder.processedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getEventId() {
        return eventId;
    }

    public String getConsumerName() {
        return consumerName;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private String eventId;
        private String consumerName;
        private Instant processedAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder eventId(String eventId) {
            this.eventId = eventId;
            return this;
        }

        public Builder consumerName(String consumerName) {
            this.consumerName = consumerName;
            return this;
        }

        public Builder processedAt(Instant processedAt) {
            this.processedAt = processedAt;
            return this;
        }

        public ProcessedMessage build() {
            return new ProcessedMessage(this);
        }
    }
}
