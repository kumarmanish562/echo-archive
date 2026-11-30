-- EchoArchive Phase 04 - Archive & Collection Management
-- Database Migration V13: Add Additional Archive Indexes

-- Add full-text search indexes
CREATE INDEX idx_archive_records_title_tsv ON archive_records USING GIN (to_tsvector('english', title));
CREATE INDEX idx_archive_records_description_tsv ON archive_records USING GIN (to_tsvector('english', COALESCE(description, '')));
CREATE INDEX idx_archive_records_region_tsv ON archive_records USING GIN (to_tsvector('english', COALESCE(region, '')));

-- Add composite indexes for common queries
CREATE INDEX idx_archive_records_org_collection ON archive_records(organization_id, collection_id);
CREATE INDEX idx_archive_records_org_status ON archive_records(organization_id, status);
CREATE INDEX idx_archive_records_org_visibility ON archive_records(organization_id, visibility);
CREATE INDEX idx_archive_records_status_visibility ON archive_records(status, visibility);
CREATE INDEX idx_archive_records_category_status ON archive_records(category_id, status);

-- Comment on purpose
COMMENT ON INDEX idx_archive_records_title_tsv IS 'Full-text search on archive record titles';
COMMENT ON INDEX idx_archive_records_description_tsv IS 'Full-text search on archive record descriptions';