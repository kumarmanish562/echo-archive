package com.echoarchive.identity.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Local EchoArchive user profile mapped to Keycloak identity
 */
public class UserProfile {
    private final UUID id;
    private final String displayName;
    private final String email;
    private final String preferredLanguage;
    private final Status status;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final Instant lastLoginAt;

    public enum Status {
        REGISTERED,
        EMAIL_VERIFICATION_PENDING,
        ACTIVE,
        SUSPENDED,
        DEACTIVATED
    }

    private UserProfile(Builder builder) {
        this.id = builder.id;
        this.displayName = builder.displayName;
        this.email = builder.email;
        this.preferredLanguage = builder.preferredLanguage;
        this.status = builder.status;
        this.createdAt = builder.createdAt;
        this.updatedAt = builder.updatedAt;
        this.lastLoginAt = builder.lastLoginAt;
    }

    public UUID getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getEmail() {
        return email;
    }

    public String getPreferredLanguage() {
        return preferredLanguage;
    }

    public Status getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private String displayName;
        private String email;
        private String preferredLanguage = "en";
        private Status status = Status.REGISTERED;
        private Instant createdAt;
        private Instant updatedAt;
        private Instant lastLoginAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder displayName(String displayName) {
            this.displayName = displayName;
            return this;
        }

        public Builder email(String email) {
            this.email = email;
            return this;
        }

        public Builder preferredLanguage(String preferredLanguage) {
            this.preferredLanguage = preferredLanguage;
            return this;
        }

        public Builder status(Status status) {
            this.status = status;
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

        public Builder lastLoginAt(Instant lastLoginAt) {
            this.lastLoginAt = lastLoginAt;
            return this;
        }

        public UserProfile build() {
            return new UserProfile(this);
        }
    }
}