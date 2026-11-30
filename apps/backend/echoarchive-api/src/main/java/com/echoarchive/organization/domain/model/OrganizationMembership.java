package com.echoarchive.organization.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Organization membership with role assignment
 */
public class OrganizationMembership {
    private final UUID id;
    private final UUID organizationId;
    private final UUID userId;
    private final UUID roleId;
    private final Status status;
    private final Instant joinedAt;
    private final Instant createdAt;

    public enum Status {
        PENDING,
        ACTIVE,
        SUSPENDED,
        REMOVED
    }

    private OrganizationMembership(Builder builder) {
        this.id = builder.id;
        this.organizationId = builder.organizationId;
        this.userId = builder.userId;
        this.roleId = builder.roleId;
        this.status = builder.status;
        this.joinedAt = builder.joinedAt;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrganizationId() {
        return organizationId;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getRoleId() {
        return roleId;
    }

    public Status getStatus() {
        return status;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID organizationId;
        private UUID userId;
        private UUID roleId;
        private Status status = Status.PENDING;
        private Instant joinedAt;
        private Instant createdAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder organizationId(UUID organizationId) {
            this.organizationId = organizationId;
            return this;
        }

        public Builder userId(UUID userId) {
            this.userId = userId;
            return this;
        }

        public Builder roleId(UUID roleId) {
            this.roleId = roleId;
            return this;
        }

        public Builder status(Status status) {
            this.status = status;
            return this;
        }

        public Builder joinedAt(Instant joinedAt) {
            this.joinedAt = joinedAt;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public OrganizationMembership build() {
            return new OrganizationMembership(this);
        }
    }
}