package com.echoarchive.dispute.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Dispute response domain model
 */
public class DisputeResponse {
    private final UUID id;
    private final UUID disputeId;
    private final UUID userId;
    private final String content;
    private final ResponseType type;
    private final Instant createdAt;
    private final Instant updatedAt;

    public enum ResponseType {
        ARGUMENT,
        EVIDENCE,
        CLARIFICATION,
        WITHDRAWAL,
        CONCESSION
    }

    private DisputeResponse(Builder builder) {
        this.id = builder.id;
        this.disputeId = builder.disputeId;
        this.userId = builder.userId;
        this.content = builder.content;
        this.type = builder.type;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
    }

    public UUID getId() { return id; }
    public UUID getDisputeId() { return disputeId; }
    public UUID getUserId() { return userId; }
    public String getContent() { return content; }
    public ResponseType getType() { return type; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private UUID disputeId;
        private UUID userId;
        private String content;
        private ResponseType type;
        private Instant createdAt;
        private Instant updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder disputeId(UUID disputeId) { this.disputeId = disputeId; return this; }
        public Builder userId(UUID userId) { this.userId = userId; return this; }
        public Builder content(String content) { this.content = content; return this; }
        public Builder type(ResponseType type) { this.type = type; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(Instant updatedAt) { this.updatedAt = updatedAt; return this; }

        public DisputeResponse build() { return new DisputeResponse(this); }
    }
}
