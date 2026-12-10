-- EchoArchive Institutional Collaboration, Interoperability & External Integrations
-- Database Migration V34: Institutions, Repository Connections, Encrypted Credentials,
-- Metadata Mapping, Harvest Checkpoints, External Records, Import Review, Sync Conflicts,
-- IIIF Manifests, External References, Exports, Scoped API Keys & Audit Logs

CREATE TABLE IF NOT EXISTS institutions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name VARCHAR(250) NOT NULL,
    institution_type VARCHAR(50) NOT NULL CHECK (institution_type IN (
        'UNIVERSITY', 'MUSEUM', 'LIBRARY', 'CULTURAL_ORGANIZATION',
        'RESEARCH_INSTITUTE', 'GOVERNMENT_ARCHIVE', 'COMMUNITY_ARCHIVE',
        'HISTORICAL_SOCIETY', 'OTHER'
    )),
    description TEXT,
    website VARCHAR(500),
    country VARCHAR(100),
    location_summary VARCHAR(300),
    contact_email VARCHAR(255),
    external_identifier VARCHAR(150),
    public_visible BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_institution_org_name UNIQUE (organization_id, name)
);

CREATE INDEX IF NOT EXISTS idx_institutions_org ON institutions (organization_id);
CREATE INDEX IF NOT EXISTS idx_institutions_public ON institutions (public_visible);

CREATE TABLE IF NOT EXISTS institution_memberships (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    institution_id UUID NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_code VARCHAR(50) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_institution_member UNIQUE (institution_id, user_id)
);

CREATE TABLE IF NOT EXISTS integration_connections (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    institution_id UUID NOT NULL REFERENCES institutions(id) ON DELETE CASCADE,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    connection_name VARCHAR(250) NOT NULL,
    protocol VARCHAR(30) NOT NULL CHECK (protocol IN (
        'OAI_PMH', 'IIIF', 'REST_API', 'JSON_LD', 'MANUAL_REFERENCE'
    )),
    base_url VARCHAR(1000) NOT NULL,
    authentication_type VARCHAR(40) NOT NULL DEFAULT 'NONE' CHECK (authentication_type IN (
        'NONE', 'API_KEY', 'BEARER_TOKEN', 'BASIC_AUTH', 'OAUTH2_CLIENT'
    )),
    credential_reference VARCHAR(150),
    metadata_format VARCHAR(50) NOT NULL DEFAULT 'oai_dc',
    default_language VARCHAR(20) DEFAULT 'en',
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    allow_local_mock BOOLEAN NOT NULL DEFAULT FALSE,
    sync_frequency VARCHAR(30) NOT NULL DEFAULT 'MANUAL' CHECK (sync_frequency IN (
        'MANUAL', 'HOURLY', 'DAILY', 'WEEKLY'
    )),
    health_status VARCHAR(30) NOT NULL DEFAULT 'UNKNOWN' CHECK (health_status IN (
        'UNKNOWN', 'HEALTHY', 'DEGRADED', 'UNHEALTHY', 'DISABLED'
    )),
    last_successful_sync_at TIMESTAMPTZ,
    last_failure_message TEXT,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_integration_conn_org ON integration_connections (organization_id);
CREATE INDEX IF NOT EXISTS idx_integration_conn_inst ON integration_connections (institution_id);
CREATE INDEX IF NOT EXISTS idx_integration_conn_protocol ON integration_connections (protocol);

CREATE TABLE IF NOT EXISTS integration_credentials (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    connection_id UUID NOT NULL REFERENCES integration_connections(id) ON DELETE CASCADE,
    key_version INTEGER NOT NULL DEFAULT 1,
    credential_type VARCHAR(40) NOT NULL,
    encrypted_secret TEXT NOT NULL,
    iv_base64 VARCHAR(64) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    rotated_at TIMESTAMPTZ,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_integration_creds_conn ON integration_credentials (connection_id, active);

CREATE TABLE IF NOT EXISTS metadata_mapping_profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    institution_id UUID REFERENCES institutions(id) ON DELETE SET NULL,
    profile_name VARCHAR(200) NOT NULL,
    source_format VARCHAR(50) NOT NULL,
    version_number INTEGER NOT NULL DEFAULT 1,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS metadata_mapping_rules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    profile_id UUID NOT NULL REFERENCES metadata_mapping_profiles(id) ON DELETE CASCADE,
    source_field VARCHAR(150) NOT NULL,
    target_field VARCHAR(150) NOT NULL,
    transform_type VARCHAR(40) NOT NULL DEFAULT 'DIRECT',
    required BOOLEAN NOT NULL DEFAULT FALSE,
    default_value VARCHAR(300),
    sort_order INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS harvest_jobs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    connection_id UUID NOT NULL REFERENCES integration_connections(id) ON DELETE CASCADE,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    set_spec VARCHAR(200),
    metadata_prefix VARCHAR(50) NOT NULL DEFAULT 'oai_dc',
    from_date VARCHAR(40),
    until_date VARCHAR(40),
    status VARCHAR(30) NOT NULL DEFAULT 'QUEUED' CHECK (status IN (
        'QUEUED', 'RUNNING', 'COMPLETED', 'PARTIAL', 'FAILED', 'CANCELLED'
    )),
    discovered_count INTEGER NOT NULL DEFAULT 0,
    processed_count INTEGER NOT NULL DEFAULT 0,
    failed_count INTEGER NOT NULL DEFAULT 0,
    retry_count INTEGER NOT NULL DEFAULT 0,
    resumption_token VARCHAR(500),
    last_error TEXT,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_harvest_jobs_conn ON harvest_jobs (connection_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_harvest_jobs_org ON harvest_jobs (organization_id, status);

CREATE TABLE IF NOT EXISTS harvest_checkpoints (
    connection_id UUID PRIMARY KEY REFERENCES integration_connections(id) ON DELETE CASCADE,
    metadata_prefix VARCHAR(50) NOT NULL,
    last_resumption_token VARCHAR(500),
    last_datestamp VARCHAR(60),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS external_metadata_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    connection_id UUID NOT NULL REFERENCES integration_connections(id) ON DELETE CASCADE,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    external_identifier VARCHAR(350) NOT NULL,
    metadata_format VARCHAR(50) NOT NULL,
    original_metadata TEXT NOT NULL,
    normalized_metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    unknown_fields JSONB NOT NULL DEFAULT '{}'::jsonb,
    validation_warnings JSONB NOT NULL DEFAULT '[]'::jsonb,
    metadata_hash CHAR(64) NOT NULL,
    record_status VARCHAR(30) NOT NULL DEFAULT 'DISCOVERED' CHECK (record_status IN (
        'DISCOVERED', 'PREVIEWED', 'VALIDATION_FAILED', 'READY_FOR_IMPORT',
        'PENDING_REVIEW', 'IMPORTED', 'SKIPPED', 'REJECTED', 'FAILED', 'DELETED_AT_SOURCE'
    )),
    duplicate_archive_record_id UUID REFERENCES archive_records(id) ON DELETE SET NULL,
    rights_statement TEXT,
    attribution TEXT,
    source_url VARCHAR(1000),
    source_updated_at VARCHAR(80),
    harvested_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_ext_meta_conn_identifier UNIQUE (connection_id, external_identifier)
);

CREATE INDEX IF NOT EXISTS idx_ext_meta_org_status ON external_metadata_records (organization_id, record_status);

CREATE TABLE IF NOT EXISTS import_jobs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    external_metadata_record_id UUID NOT NULL REFERENCES external_metadata_records(id) ON DELETE CASCADE,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    collection_id UUID REFERENCES collections(id) ON DELETE SET NULL,
    mapping_profile_id UUID REFERENCES metadata_mapping_profiles(id) ON DELETE SET NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING_REVIEW' CHECK (status IN (
        'DISCOVERED', 'PREVIEWED', 'VALIDATION_FAILED', 'READY_FOR_IMPORT',
        'PENDING_REVIEW', 'IMPORTED', 'SKIPPED', 'REJECTED', 'FAILED'
    )),
    duplicate_detected BOOLEAN NOT NULL DEFAULT FALSE,
    proposed_payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    review_notes TEXT,
    reviewed_by UUID REFERENCES users(id),
    reviewed_at TIMESTAMPTZ,
    imported_archive_record_id UUID REFERENCES archive_records(id) ON DELETE SET NULL,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_import_jobs_org_status ON import_jobs (organization_id, status);

CREATE TABLE IF NOT EXISTS imported_record_mappings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    connection_id UUID NOT NULL REFERENCES integration_connections(id) ON DELETE CASCADE,
    external_metadata_record_id UUID NOT NULL UNIQUE REFERENCES external_metadata_records(id) ON DELETE CASCADE,
    archive_record_id UUID NOT NULL REFERENCES archive_records(id) ON DELETE CASCADE,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    mapping_status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    mapping_version INTEGER NOT NULL DEFAULT 1,
    externally_managed_fields JSONB NOT NULL DEFAULT '["title","description"]'::jsonb,
    imported_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_synchronized_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS external_references (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    archive_record_id UUID REFERENCES archive_records(id) ON DELETE CASCADE,
    source_institution VARCHAR(250) NOT NULL,
    external_identifier VARCHAR(300) NOT NULL,
    source_url VARCHAR(1000) NOT NULL,
    reference_type VARCHAR(40) NOT NULL CHECK (reference_type IN (
        'RELATED_SOURCE', 'ORIGINAL_SOURCE', 'DIGITAL_SURROGATE',
        'SUPPLEMENTARY_DOCUMENT', 'EXTERNAL_RESEARCH', 'RELATED_COLLECTION'
    )),
    attribution TEXT NOT NULL,
    rights_statement TEXT,
    access_status VARCHAR(30) NOT NULL DEFAULT 'PUBLIC' CHECK (access_status IN (
        'PUBLIC', 'RESTRICTED', 'ORGANIZATION_ONLY'
    )),
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ext_refs_org ON external_references (organization_id);
CREATE INDEX IF NOT EXISTS idx_ext_refs_record ON external_references (archive_record_id);

CREATE TABLE IF NOT EXISTS iiif_manifests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    connection_id UUID REFERENCES integration_connections(id) ON DELETE SET NULL,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    manifest_url VARCHAR(1000) NOT NULL,
    iiif_version VARCHAR(30) NOT NULL,
    label VARCHAR(500) NOT NULL,
    attribution TEXT,
    license_url VARCHAR(1000),
    description TEXT,
    canvas_count INTEGER NOT NULL DEFAULT 0,
    manifest_metadata JSONB NOT NULL DEFAULT '[]'::jsonb,
    canvases JSONB NOT NULL DEFAULT '[]'::jsonb,
    validated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID NOT NULL REFERENCES users(id)
);

CREATE INDEX IF NOT EXISTS idx_iiif_manifests_org ON iiif_manifests (organization_id, validated_at DESC);

CREATE TABLE IF NOT EXISTS synchronization_jobs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    connection_id UUID NOT NULL REFERENCES integration_connections(id) ON DELETE CASCADE,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    sync_mode VARCHAR(30) NOT NULL CHECK (sync_mode IN (
        'MANUAL', 'SCHEDULED', 'INCREMENTAL', 'FULL_REHARVEST', 'METADATA_ONLY'
    )),
    status VARCHAR(30) NOT NULL DEFAULT 'RUNNING' CHECK (status IN (
        'RUNNING', 'COMPLETED', 'CONFLICTS_PENDING', 'FAILED'
    )),
    changes_detected INTEGER NOT NULL DEFAULT 0,
    conflicts_detected INTEGER NOT NULL DEFAULT 0,
    applied_count INTEGER NOT NULL DEFAULT 0,
    last_error TEXT,
    started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS synchronization_changes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sync_job_id UUID NOT NULL REFERENCES synchronization_jobs(id) ON DELETE CASCADE,
    imported_mapping_id UUID NOT NULL REFERENCES imported_record_mappings(id) ON DELETE CASCADE,
    field_name VARCHAR(100) NOT NULL,
    previous_value TEXT,
    external_value TEXT,
    internal_protected BOOLEAN NOT NULL DEFAULT TRUE,
    resolution_status VARCHAR(30) NOT NULL DEFAULT 'CONFLICT_PENDING_REVIEW' CHECK (resolution_status IN (
        'APPLIED', 'CONFLICT_PENDING_REVIEW', 'KEPT_INTERNAL', 'ACCEPTED_EXTERNAL'
    )),
    resolved_by UUID REFERENCES users(id),
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS export_jobs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    requested_by UUID NOT NULL REFERENCES users(id),
    collection_id UUID REFERENCES collections(id) ON DELETE SET NULL,
    format VARCHAR(30) NOT NULL CHECK (format IN (
        'DUBLIN_CORE_XML', 'CSV', 'JSON', 'JSON_LD'
    )),
    filter_criteria JSONB NOT NULL DEFAULT '{}'::jsonb,
    status VARCHAR(30) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN (
        'QUEUED', 'RUNNING', 'COMPLETED', 'FAILED', 'EXPIRED'
    )),
    record_count INTEGER NOT NULL DEFAULT 0,
    content_payload TEXT,
    storage_key VARCHAR(500),
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    downloaded_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_export_jobs_org ON export_jobs (organization_id, created_at DESC);

CREATE TABLE IF NOT EXISTS integration_api_keys (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    key_name VARCHAR(150) NOT NULL,
    key_prefix VARCHAR(24) NOT NULL,
    key_hash CHAR(64) NOT NULL UNIQUE,
    scopes JSONB NOT NULL DEFAULT '[]'::jsonb,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    expires_at TIMESTAMPTZ,
    last_used_at TIMESTAMPTZ,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS integration_audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID REFERENCES organizations(id) ON DELETE CASCADE,
    actor_user_id UUID REFERENCES users(id),
    action VARCHAR(100) NOT NULL,
    target_type VARCHAR(80) NOT NULL,
    target_id UUID,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_int_audit_org ON integration_audit_logs (organization_id, created_at DESC);
