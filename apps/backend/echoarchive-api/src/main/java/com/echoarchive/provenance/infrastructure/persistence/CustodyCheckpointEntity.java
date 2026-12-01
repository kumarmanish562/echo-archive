package com.echoarchive.provenance.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * JPA entity for custody checkpoint
 */
@Entity
@Table(name = "custody_checkpoints", indexes = {
    @Index(name = "idx_checkpoint_organization", columnList = "organization_id"),
    @Index(name = "idx_checkpoint_record", columnList = "archive_record_id")
})
public class CustodyCheckpointEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "archive_record_id", nullable = false)
    private UUID archiveRecordId;
    
    @Column(name = "checkpoint_type", nullable = false)
    private String checkpointType;
    
    @Column(name = "checkpoint_timestamp", nullable = false)
    private LocalDateTime checkpointTimestamp;
    
    @Column(name = "verified_by", nullable = false)
    private UUID verifiedBy;
    
    @Column(name = "checksum", nullable = false)
    private String checksum;
    
    @Column(name = "previous_checksum")
    private String previousChecksum;
    
    @Column(name = "notes")
    private String notes;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    // Constructors
    public CustodyCheckpointEntity() {}
    
    // Getters and setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    
    public UUID getArchiveRecordId() { return archiveRecordId; }
    public void setArchiveRecordId(UUID archiveRecordId) { this.archiveRecordId = archiveRecordId; }
    
    public String getCheckpointType() { return checkpointType; }
    public void setCheckpointType(String checkpointType) { this.checkpointType = checkpointType; }
    
    public LocalDateTime getCheckpointTimestamp() { return checkpointTimestamp; }
    public void setCheckpointTimestamp(LocalDateTime checkpointTimestamp) { this.checkpointTimestamp = checkpointTimestamp; }
    
    public UUID getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(UUID verifiedBy) { this.verifiedBy = verifiedBy; }
    
    public String getChecksum() { return checksum; }
    public void setChecksum(String checksum) { this.checksum = checksum; }
    
    public String getPreviousChecksum() { return previousChecksum; }
    public void setPreviousChecksum(String previousChecksum) { this.previousChecksum = previousChecksum; }
    
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
