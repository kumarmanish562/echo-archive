package com.echoarchive.audit.domain.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Audit log for administrative and security actions
 */
public class AuditLog {
    private final UUID id;
    private final UUID actorUserId;
    private final UUID organizationId;
    private final String action;
    private final String resourceType;
    private final UUID resourceId;
    private final UUID requestId;
    private final Map<String, Object> beforeValues;
    private final Map<String, Object> afterValues;
    private final Map<String, Object> metadata;
    private final Instant createdAt;

    private AuditLog(Builder builder) {
        this.id = builder.id;
        this.actorUserId = builder.actorUserId;
        this.organizationId = builder.organizationId;
        this.action = builder.action;
        this.resourceType = builder.resourceType;
        this.resourceId = builder.resourceId;
        this.requestId = builder.requestId;
        this.beforeValues = builder.beforeValues;
        this.afterValues = builder.afterValues;
        this.metadata = builder.metadata;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getActorUserId() {
        return actorUserId;
    }

    public UUID getOrganizationId() {
        return organizationId;
    }

    public String getAction() {
        return action;
    }

    public String getResourceType() {
        return resourceType;
    }

    public UUID getResourceId() {
        return resourceId;
    }

    public UUID getRequestId() {
        return requestId;
    }

    public Map<String, Object> getBeforeValues() {
        return beforeValues;
    }

    public Map<String, Object> getAfterValues() {
        return afterValues;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID actorUserId;
        private UUID organizationId;
        private String action;
        private String resourceType;
        private UUID resourceId;
        private UUID requestId;
        private Map<String, Object> beforeValues;
        private Map<String, Object> afterValues;
        private Map<String, Object> metadata;
        private Instant createdAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder actorUserId(UUID actorUserId) {
            this.actorUserId = actorUserId;
            return this;
        }

        public Builder organizationId(UUID organizationId) {
            this.organizationId = organizationId;
            return this;
        }

        public Builder action(String action) {
            this.action = action;
            return this;
        }

        public Builder resourceType(String resourceType) {
            this.resourceType = resourceType;
            return this;
        }

        public Builder resourceId(UUID resourceId) {
            this.resourceId = resourceId;
            return this;
        }

        public Builder requestId(UUID requestId) {
            this.requestId = requestId;
            return this;
        }

        public Builder beforeValues(Map<String, Object> beforeValues) {
            this.beforeValues = beforeValues;
            return this;
        }

        public Builder afterValues(Map<String, Object> afterValues) {
            this.afterValues = afterValues;
            return this;
        }

        public Builder metadata(Map<String, Object> metadata) {
            this.metadata = metadata;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public AuditLog build() {
            return new AuditLog(this);
        }
    }
}