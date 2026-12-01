package com.echoarchive.provenance.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Custody checkpoint for digital integrity
 */
public class CustodyCheckpoint {
    private final UUID id;
    private final UUID mediaAssetId;
    private final String originalChecksum;
    private final String currentChecksum;
    private final String hashAlgorithm;
    private final Boolean integrityVerified;
    private final String verificationNotes;
    private final UUID verifiedBy;
    private final Instant verifiedAt;
    private final Instant createdAt;

    private CustodyCheckpoint(Builder builder) {
        this.id = builder.id;
        this.mediaAssetId = builder.mediaAssetId;
        this.originalChecksum = builder.originalChecksum;
        this.currentChecksum = builder.currentChecksum;
        this.hashAlgorithm = builder.hashAlgorithm;
        this.integrityVerified = builder.integrityVerified;
        this.verificationNotes = builder.verificationNotes;
        this.verifiedBy = builder.verifiedBy;
        this.verifiedAt = builder.verifiedAt;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() { return id; }
    public UUID getMediaAssetId() { return mediaAssetId; }
    public String getOriginalChecksum() { return originalChecksum; }
    public String getCurrentChecksum() { return currentChecksum; }
    public String getHashAlgorithm() { return hashAlgorithm; }
    public Boolean getIntegrityVerified() { return integrityVerified; }
    public String getVerificationNotes() { return verificationNotes; }
    public UUID getVerifiedBy() { return verifiedBy; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public Instant getCreatedAt() { return createdAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private UUID mediaAssetId;
        private String originalChecksum;
        private String currentChecksum;
        private String hashAlgorithm = "SHA-256";
        private Boolean integrityVerified;
        private String verificationNotes;
        private UUID verifiedBy;
        private Instant verifiedAt;
        private Instant createdAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder mediaAssetId(UUID mediaAssetId) { this.mediaAssetId = mediaAssetId; return this; }
        public Builder originalChecksum(String originalChecksum) { this.originalChecksum = originalChecksum; return this; }
        public Builder currentChecksum(String currentChecksum) { this.currentChecksum = currentChecksum; return this; }
        public Builder hashAlgorithm(String hashAlgorithm) { this.hashAlgorithm = hashAlgorithm; return this; }
        public Builder integrityVerified(Boolean integrityVerified) { this.integrityVerified = integrityVerified; return this; }
        public Builder verificationNotes(String verificationNotes) { this.verificationNotes = verificationNotes; return this; }
        public Builder verifiedBy(UUID verifiedBy) { this.verifiedBy = verifiedBy; return this; }
        public Builder verifiedAt(Instant verifiedAt) { this.verifiedAt = verifiedAt; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public CustodyCheckpoint build() { return new CustodyCheckpoint(this); }
    }
}
