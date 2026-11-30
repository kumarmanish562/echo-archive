-- EchoArchive Phase 04 - Archive & Collection Management
-- Database Migration V09: Create Archive Record Tags Table

CREATE TABLE archive_record_tags (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    archive_record_id UUID NOT NULL REFERENCES archive_records(id) ON DELETE CASCADE,
    tag VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    
    UNIQUE(archive_record_id, tag)
);

-- Create indexes
CREATE INDEX idx_archive_record_tags_record_id ON archive_record_tags(archive_record_id);
CREATE INDEX idx_archive_record_tags_tag ON archive_record_tags(tag);

-- Comment on purpose
COMMENT ON TABLE archive_record_tags IS 'Record tags for categorization and search';