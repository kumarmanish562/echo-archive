-- EchoArchive Phase 04 - Archive & Collection Management
-- Database Migration V11: Create Archive Records Table

CREATE TABLE archive_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    collection_id UUID NOT NULL REFERENCES collections(id) ON DELETE CASCADE,
    title VARCHAR(300) NOT NULL,
    slug VARCHAR(200) NOT NULL,
    description TEXT,
    category_id UUID NOT NULL REFERENCES archive_categories(id),
    primary_language_id UUID NOT NULL REFERENCES languages(id),
    historical_period_id UUID REFERENCES historical_periods(id),
    region VARCHAR(200),
    creator VARCHAR(200),
    contributor_id UUID REFERENCES users(id),
    visibility VARCHAR(30) NOT NULL DEFAULT 'ORGANIZATION',
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_by UUID NOT NULL REFERENCES users(id),
    updated_by UUID REFERENCES users(id),
    version_number INTEGER NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    
    CONSTRAINT uq_record_org_slug UNIQUE (organization_id, slug),
    CONSTRAINT uq_record_collection_slug UNIQUE (collection_id, slug)
);

-- Create indexes
CREATE INDEX idx_archive_records_organization_id ON archive_records(organization_id);
CREATE INDEX idx_archive_records_collection_id ON archive_records(collection_id);
CREATE INDEX idx_archive_records_category_id ON archive_records(category_id);
CREATE INDEX idx_archive_records_primary_language_id ON archive_records(primary_language_id);
CREATE INDEX idx_archive_records_historical_period_id ON archive_records(historical_period_id);
CREATE INDEX idx_archive_records_status ON archive_records(status);
CREATE INDEX idx_archive_records_visibility ON archive_records(visibility);
CREATE INDEX idx_archive_records_created_at ON archive_records(created_at);
CREATE INDEX idx_archive_records_contributor_id ON archive_records(contributor_id);

-- Comment on purpose
COMMENT ON TABLE archive_records IS 'Cultural archive records';
COMMENT ON COLUMN archive_records.visibility IS 'PUBLIC, ORGANIZATION, RESTRICTED';
COMMENT ON COLUMN archive_records.status IS 'DRAFT, SUBMITTED, IN_REVIEW, PUBLISHED, REJECTED, ARCHIVED';