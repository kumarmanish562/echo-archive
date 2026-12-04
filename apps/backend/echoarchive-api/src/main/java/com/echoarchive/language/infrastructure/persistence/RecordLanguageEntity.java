package com.echoarchive.language.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "record_languages")
public class RecordLanguageEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "archive_record_id", nullable = false)
    private UUID archiveRecordId;

    @Column(name = "language_id", nullable = false)
    private UUID languageId;

    @Column(name = "dialect_id")
    private UUID dialectId;

    @Column(name = "is_original", nullable = false)
    private boolean isOriginal;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getArchiveRecordId() { return archiveRecordId; }
    public void setArchiveRecordId(UUID archiveRecordId) { this.archiveRecordId = archiveRecordId; }
    public UUID getLanguageId() { return languageId; }
    public void setLanguageId(UUID languageId) { this.languageId = languageId; }
    public UUID getDialectId() { return dialectId; }
    public void setDialectId(UUID dialectId) { this.dialectId = dialectId; }
    public boolean isOriginal() { return isOriginal; }
    public void setOriginal(boolean original) { isOriginal = original; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
