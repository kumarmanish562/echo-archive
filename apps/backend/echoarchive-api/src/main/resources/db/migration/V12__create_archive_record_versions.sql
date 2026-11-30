-- EchoArchive Phase 04 - Archive & Collection Management
-- Database Migration V12: Create Archive Record Versions Table

CREATE TABLE archive_record_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    archive_record_id UUID NOT NULL REFERENCES archive_records(id) ON DELETE CASCADE,
    version_number INTEGER NOT NULL,
    snapshot JSONB NOT NULL,
    change_summary TEXT,
    changed_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    
    CONSTRAINT uq_record_version UNIQUE (archive_record_id, version_number)
);

-- Create indexes
CREATE INDEX idx_archive_record_versions_record_id ON archive_record_versions(archive_record_id);
CREATE INDEX idx_archive_record_versions_version_number ON archive_record_versions(version_number);
CREATE INDEX idx_archive_record_versions_changed_by ON archive_record_versions(changed_by);
CREATE INDEX idx_archive_record_versions_created_at ON archive_record_versions(created_at);

-- Comment on purpose
COMMENT ON TABLE archive_record_versions IS 'Immutable record revision snapshots';