package com.echoarchive.authorization.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Role-permission mapping
 */
public class RolePermission {
    private final UUID id;
    private final UUID roleId;
    private final UUID permissionId;
    private final Instant createdAt;

    private RolePermission(Builder builder) {
        this.id = builder.id;
        this.roleId = builder.roleId;
        this.permissionId = builder.permissionId;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getRoleId() {
        return roleId;
    }

    public UUID getPermissionId() {
        return permissionId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID roleId;
        private UUID permissionId;
        private Instant createdAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder roleId(UUID roleId) {
            this.roleId = roleId;
            return this;
        }

        public Builder permissionId(UUID permissionId) {
            this.permissionId = permissionId;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public RolePermission build() {
            return new RolePermission(this);
        }
    }
}