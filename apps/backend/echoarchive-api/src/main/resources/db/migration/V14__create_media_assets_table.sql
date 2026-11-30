-- Create media assets table
CREATE TABLE IF NOT EXISTS media_assets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL,
    archive_record_id UUID,
    uploaded_by_id UUID NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    object_key VARCHAR(512) NOT NULL UNIQUE,
    bucket_name VARCHAR(255) NOT NULL,
    media_type VARCHAR(50) NOT NULL CHECK (media_type IN ('IMAGE', 'VIDEO', 'AUDIO', 'DOCUMENT', 'MODEL_3D')),
    detected_mime_type VARCHAR(255),
    file_extension VARCHAR(20),
    file_size_bytes BIGINT NOT NULL,
    checksum_sha256 VARCHAR(64),
    status VARCHAR(50) NOT NULL DEFAULT 'INITIATED' CHECK (status IN ('INITIATED', 'UPLOADED', 'PROCESSING', 'VERIFIED', 'DEGRADED', 'DELETED')),
    visibility VARCHAR(50) NOT NULL DEFAULT 'ORGANIZATION' CHECK (visibility IN ('PUBLIC', 'ORGANIZATION', 'RESTRICTED')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    verified_at TIMESTAMP WITH TIME ZONE,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for performance
CREATE INDEX IF NOT EXISTS idx_media_assets_organization ON media_assets(organization_id);
CREATE INDEX IF NOT EXISTS idx_media_assets_archive_record ON media_assets(archive_record_id);
CREATE INDEX IF NOT EXISTS idx_media_assets_uploaded_by ON media_assets(uploaded_by_id);
CREATE INDEX IF NOT EXISTS idx_media_assets_status ON media_assets(status);
CREATE INDEX IF NOT EXISTS idx_media_assets_object_key ON media_assets(object_key);

-- Create upload sessions table
CREATE TABLE IF NOT EXISTS upload_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL,
    uploaded_by_id UUID NOT NULL,
    session_key VARCHAR(512) NOT NULL UNIQUE,
    original_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(255),
    total_size_bytes BIGINT NOT NULL,
    total_parts INTEGER NOT NULL,
    completed_parts INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(50) NOT NULL DEFAULT 'INITIATED' CHECK (status IN ('INITIATED', 'PARTS_UPLOADED', 'COMPLETING', 'COMPLETED', 'ABORTED')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    completed_at TIMESTAMP WITH TIME ZONE
);

-- Create indexes for upload sessions
CREATE INDEX IF NOT EXISTS idx_upload_sessions_organization ON upload_sessions(organization_id);
CREATE INDEX IF NOT EXISTS idx_upload_sessions_uploaded_by ON upload_sessions(uploaded_by_id);
CREATE INDEX IF NOT EXISTS idx_upload_sessions_status ON upload_sessions(status);
CREATE INDEX IF NOT EXISTS idx_upload_sessions_session_key ON upload_sessions(session_key);
CREATE INDEX IF NOT EXISTS idx_upload_sessions_expires_at ON upload_sessions(expires_at);

-- Add foreign key constraints
ALTER TABLE media_assets 
ADD CONSTRAINT fk_media_assets_organization 
FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE;

ALTER TABLE media_assets 
ADD CONSTRAINT fk_media_assets_archive_record 
FOREIGN KEY (archive_record_id) REFERENCES archive_records(id) ON DELETE SET NULL;

ALTER TABLE media_assets 
ADD CONSTRAINT fk_media_assets_uploaded_by 
FOREIGN KEY (uploaded_by_id) REFERENCES users(id) ON DELETE CASCADE;

ALTER TABLE upload_sessions 
ADD CONSTRAINT fk_upload_sessions_organization 
FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE;

ALTER TABLE upload_sessions 
ADD CONSTRAINT fk_upload_sessions_uploaded_by 
FOREIGN KEY (uploaded_by_id) REFERENCES users(id) ON DELETE CASCADE;
