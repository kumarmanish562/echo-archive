package com.echoarchive.identity.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * External identity provider mapping for a user
 */
public class UserIdentity {
    private final UUID id;
    private final UUID userId;
    private final Provider provider;
    private final String providerSubject;
    private final Instant createdAt;

    public enum Provider {
        KEYCLOAK
    }

    private UserIdentity(Builder builder) {
        this.id = builder.id;
        this.userId = builder.userId;
        this.provider = builder.provider;
        this.providerSubject = builder.providerSubject;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public Provider getProvider() {
        return provider;
    }

    public String getProviderSubject() {
        return providerSubject;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID userId;
        private Provider provider;
        private String providerSubject;
        private Instant createdAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder userId(UUID userId) {
            this.userId = userId;
            return this;
        }

        public Builder provider(Provider provider) {
            this.provider = provider;
            return this;
        }

        public Builder providerSubject(String providerSubject) {
            this.providerSubject = providerSubject;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public UserIdentity build() {
            return new UserIdentity(this);
        }
    }
}