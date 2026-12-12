-- EchoArchive Production Security, Performance, Reliability & Governance
-- Database Migration V36: Data Classification, Independent Cultural Rights Policies,
-- Consent Records, Cultural Restriction Review Workflow, User Data Exports,
-- Preservation-Safe Deletion Lifecycle, Worker Dead-Letters/Heartbeats & Backup Verification

CREATE TABLE IF NOT EXISTS data_classification_policies (
    resource_type VARCHAR(80) PRIMARY KEY,
    classification VARCHAR(30) NOT NULL CHECK (classification IN (
        'PUBLIC', 'INTERNAL', 'RESTRICTED', 'SENSITIVE', 'SECRET'
    )),
    retention_days INTEGER NOT NULL DEFAULT 3650,
    encryption_required BOOLEAN NOT NULL DEFAULT TRUE,
    owner_role VARCHAR(60) NOT NULL,
    permitted_purposes JSONB NOT NULL DEFAULT '[]'::jsonb,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO data_classification_policies (resource_type, classification, retention_days, encryption_required, owner_role, permitted_purposes) VALUES
    ('ARCHIVE_PUBLIC_METADATA', 'PUBLIC', 36500, FALSE, 'ARCHIVE_MANAGER', '["DISCOVERY","RESEARCH","PUBLIC_CATALOG"]'::jsonb),
    ('ORGANIZATION_WORKING_DRAFT', 'INTERNAL', 3650, TRUE, 'ARCHIVE_MANAGER', '["EDITORIAL","REVIEW"]'::jsonb),
    ('PRIVATE_EVIDENCE_AND_NOTES', 'RESTRICTED', 3650, TRUE, 'ORG_ADMIN', '["VERIFICATION","AUDIT"]'::jsonb),
    ('ORAL_HISTORY_AND_PROTECTED_COORDS', 'SENSITIVE', 36500, TRUE, 'COMMUNITY_REVIEWER', '["CONSENTED_PRESERVATION"]'::jsonb),
    ('CREDENTIALS_AND_SIGNING_KEYS', 'SECRET', 365, TRUE, 'PLATFORM_ADMIN', '["AUTHENTICATION","INTEGRATION_TRANSPORT"]'::jsonb),
    ('TEMPORARY_EXPORT_ARTIFACT', 'INTERNAL', 7, TRUE, 'ORG_ADMIN', '["AUTHORIZED_EXPORT"]'::jsonb)
ON CONFLICT (resource_type) DO NOTHING;

CREATE TABLE IF NOT EXISTS cultural_rights_policies (
    archive_record_id UUID PRIMARY KEY REFERENCES archive_records(id) ON DELETE CASCADE,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    record_visibility VARCHAR(30) NOT NULL DEFAULT 'ORGANIZATION' CHECK (record_visibility IN (
        'PUBLIC', 'ORGANIZATION', 'RESTRICTED'
    )),
    media_view_allowed BOOLEAN NOT NULL DEFAULT TRUE,
    media_download_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    media_reproduce_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    translate_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    ai_index_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    ai_process_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    precise_location_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    export_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    commercial_use_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    policy_version INTEGER NOT NULL DEFAULT 1,
    updated_by UUID REFERENCES users(id),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_cultural_rights_org ON cultural_rights_policies (organization_id);

CREATE TABLE IF NOT EXISTS consent_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    archive_record_id UUID REFERENCES archive_records(id) ON DELETE CASCADE,
    media_asset_id UUID REFERENCES media_assets(id) ON DELETE SET NULL,
    subject_name VARCHAR(250) NOT NULL,
    representative_name VARCHAR(250),
    purpose VARCHAR(150) NOT NULL,
    scope TEXT NOT NULL,
    authorized_usages JSONB NOT NULL DEFAULT '[]'::jsonb,
    evidence_reference VARCHAR(500),
    consent_date TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,
    revocation_reason TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN (
        'ACTIVE', 'EXPIRED', 'REVOKED'
    )),
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_consent_org_status ON consent_records (organization_id, status);
CREATE INDEX IF NOT EXISTS idx_consent_record ON consent_records (archive_record_id);

CREATE TABLE IF NOT EXISTS cultural_restriction_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    archive_record_id UUID NOT NULL REFERENCES archive_records(id) ON DELETE CASCADE,
    requested_by UUID NOT NULL REFERENCES users(id),
    concern_summary TEXT NOT NULL,
    requested_restriction_level VARCHAR(40) NOT NULL CHECK (requested_restriction_level IN (
        'SACRED_RESTRICTED', 'COMMUNITY_ONLY', 'DISABLE_AI_PROCESSING',
        'HIDE_PRECISE_LOCATION', 'REVOKE_PUBLIC_EXPORT'
    )),
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED' CHECK (status IN (
        'SUBMITTED', 'UNDER_REVIEW', 'APPROVED', 'REJECTED'
    )),
    reviewed_by UUID REFERENCES users(id),
    decision_rationale TEXT,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_restriction_req_org_status ON cultural_restriction_requests (organization_id, status);

CREATE TABLE IF NOT EXISTS user_data_exports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN (
        'QUEUED', 'COMPLETED', 'EXPIRED'
    )),
    payload_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    record_count INTEGER NOT NULL DEFAULT 0,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_user_data_exports_user ON user_data_exports (user_id, created_at DESC);

CREATE TABLE IF NOT EXISTS deletion_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    organization_id UUID REFERENCES organizations(id) ON DELETE SET NULL,
    scope VARCHAR(40) NOT NULL CHECK (scope IN (
        'USER_ACCOUNT', 'USER_PROFILE_ONLY', 'SPECIFIC_CONTRIBUTIONS'
    )),
    reason TEXT,
    lifecycle_status VARCHAR(30) NOT NULL DEFAULT 'REVIEW_REQUIRED' CHECK (lifecycle_status IN (
        'ACTIVE', 'REVIEW_REQUIRED', 'RETAINED', 'RESTRICTED',
        'ANONYMIZED', 'DELETION_PENDING', 'PURGED'
    )),
    preserved_archive_count INTEGER NOT NULL DEFAULT 0,
    anonymized_records_count INTEGER NOT NULL DEFAULT 0,
    reviewer_id UUID REFERENCES users(id),
    decision_notes TEXT,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_deletion_reqs_user ON deletion_requests (user_id, created_at DESC);

CREATE TABLE IF NOT EXISTS job_dead_letters (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_module VARCHAR(60) NOT NULL,
    job_id UUID NOT NULL,
    topic VARCHAR(180),
    failure_classification VARCHAR(40) NOT NULL CHECK (failure_classification IN (
        'TRANSIENT', 'PERMANENT_VALIDATION', 'TIMEOUT', 'RESOURCE_UNAVAILABLE'
    )),
    attempt_count INTEGER NOT NULL DEFAULT 1,
    error_summary TEXT NOT NULL,
    correlation_id VARCHAR(120),
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    resolved_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_dead_letters_unresolved ON job_dead_letters (resolved, created_at DESC);

CREATE TABLE IF NOT EXISTS worker_heartbeats (
    worker_name VARCHAR(120) PRIMARY KEY,
    job_id UUID,
    status VARCHAR(30) NOT NULL DEFAULT 'IDLE' CHECK (status IN (
        'IDLE', 'PROCESSING', 'STALLED', 'STOPPED'
    )),
    lease_expires_at TIMESTAMPTZ,
    last_heartbeat_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS backup_verification_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    backup_label VARCHAR(180) NOT NULL,
    target_database VARCHAR(120) NOT NULL,
    status VARCHAR(30) NOT NULL CHECK (status IN ('PASSED', 'FAILED')),
    record_count_verified BIGINT NOT NULL DEFAULT 0,
    checksum_verified BOOLEAN NOT NULL DEFAULT FALSE,
    rpo_minutes INTEGER,
    rto_seconds INTEGER,
    duration_ms BIGINT NOT NULL DEFAULT 0,
    notes TEXT,
    executed_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_backup_verifications_time ON backup_verification_runs (created_at DESC);
