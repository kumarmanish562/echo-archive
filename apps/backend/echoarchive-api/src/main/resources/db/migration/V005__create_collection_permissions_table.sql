-- EchoArchive Phase 03 - Identity & Access Management
-- Database Migration V005: Create Collection Permissions Table

-- Collection permissions table (collection table created in Phase 04)
CREATE TABLE collection_permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    collection_id UUID NOT NULL,
    principal_type VARCHAR(30) NOT NULL,
    principal_id UUID NOT NULL,
    permission VARCHAR(60) NOT NULL,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Create indexes
CREATE INDEX idx_collection_permissions_collection_id ON collection_permissions(collection_id);
CREATE INDEX idx_collection_permissions_principal ON collection_permissions(principal_type, principal_id);
CREATE INDEX idx_collection_permissions_permission ON collection_permissions(permission);

-- Comment on purpose
COMMENT ON TABLE collection_permissions IS 'Resource-level access rules for collections';