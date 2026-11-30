-- EchoArchive Phase 04 - Archive & Collection Management
-- Database Migration V10: Create Collections Table

CREATE TABLE collections (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name VARCHAR(200) NOT NULL,
    slug VARCHAR(180) NOT NULL,
    description TEXT,
    cover_asset_id UUID,
    visibility VARCHAR(30) NOT NULL DEFAULT 'ORGANIZATION',
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_by UUID NOT NULL REFERENCES users(id),
    updated_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    
    CONSTRAINT uq_collection_org_slug UNIQUE (organization_id, slug)
);

-- Create indexes
CREATE INDEX idx_collections_organization_id ON collections(organization_id);
CREATE INDEX idx_collections_status ON collections(status);
CREATE INDEX idx_collections_visibility ON collections(visibility);
CREATE INDEX idx_collections_slug ON collections(slug);
CREATE INDEX idx_collections_created_by ON collections(created_by);

-- Comment on purpose
COMMENT ON TABLE collections IS 'Collection records for organizing archive materials';
COMMENT ON COLUMN collections.visibility IS 'PUBLIC, ORGANIZATION, RESTRICTED';
COMMENT ON COLUMN collections.status IS 'DRAFT, ACTIVE, ARCHIVED, DELETED';