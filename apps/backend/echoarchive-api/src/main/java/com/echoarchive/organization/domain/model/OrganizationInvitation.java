package com.echoarchive.organization.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Organization invitation for member onboarding
 */
public class OrganizationInvitation {
    private final UUID id;
    private final UUID organizationId;
    private final String invitedEmail;
    private final UUID roleId;
    private final String tokenHash;
    private final Status status;
    private final Instant expiresAt;
    private final UUID acceptedById;
    private final UUID createdById;
    private final Instant createdAt;

    public enum Status {
        PENDING,
        ACCEPTED,
        REVOKED,
        EXPIRED
    }

    private OrganizationInvitation(Builder builder) {
        this.id = builder.id;
        this.organizationId = builder.organizationId;
        this.invitedEmail = builder.invitedEmail;
        this.roleId = builder.roleId;
        this.tokenHash = builder.tokenHash;
        this.status = builder.status;
        this.expiresAt = builder.expiresAt;
        this.acceptedById = builder.acceptedById;
        this.createdById = builder.createdById;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrganizationId() {
        return organizationId;
    }

    public String getInvitedEmail() {
        return invitedEmail;
    }

    public UUID getRoleId() {
        return roleId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Status getStatus() {
        return status;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public UUID getAcceptedById() {
        return acceptedById;
    }

    public UUID getCreatedById() {
        return createdById;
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
        private String invitedEmail;
        private UUID roleId;
        private String tokenHash;
        private Status status = Status.PENDING;
        private Instant expiresAt;
        private UUID acceptedById;
        private UUID createdById;
        private Instant createdAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder organizationId(UUID organizationId) {
            this.organizationId = organizationId;
            return this;
        }

        public Builder invitedEmail(String invitedEmail) {
            this.invitedEmail = invitedEmail;
            return this;
        }

        public Builder roleId(UUID roleId) {
            this.roleId = roleId;
            return this;
        }

        public Builder tokenHash(String tokenHash) {
            this.tokenHash = tokenHash;
            return this;
        }

        public Builder status(Status status) {
            this.status = status;
            return this;
        }

        public Builder expiresAt(Instant expiresAt) {
            this.expiresAt = expiresAt;
            return this;
        }

        public Builder acceptedById(UUID acceptedById) {
            this.acceptedById = acceptedById;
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

        public OrganizationInvitation build() {
            return new OrganizationInvitation(this);
        }
    }
}