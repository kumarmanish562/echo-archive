-- EchoArchive Analytics, Insights & Impact Measurement
-- Database Migration V30: Compatibility Dialects, Metric Definitions, Events, Snapshots,
-- Aggregation Jobs, Report Jobs & Files, User Preferences, Export Audit & Retention Policies

CREATE TABLE IF NOT EXISTS dialects (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    language_id UUID NOT NULL REFERENCES languages(id) ON DELETE CASCADE,
    name VARCHAR(150) NOT NULL,
    region VARCHAR(200),
    description TEXT,
    community_name VARCHAR(200),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_dialects_language ON dialects(language_id);

CREATE TABLE IF NOT EXISTS analytics_metric_definitions (
    metric_key VARCHAR(120) PRIMARY KEY,
    category VARCHAR(50) NOT NULL,
    display_name VARCHAR(180) NOT NULL,
    description TEXT NOT NULL,
    formula TEXT NOT NULL,
    numerator_definition TEXT NOT NULL,
    denominator_definition TEXT,
    unit VARCHAR(30) NOT NULL DEFAULT 'COUNT',
    version INTEGER NOT NULL DEFAULT 1,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO analytics_metric_definitions (metric_key, category, display_name, description, formula, numerator_definition, denominator_definition, unit) VALUES
    ('archive.total_records', 'ARCHIVE', 'Total Active Archive Records', 'Active archive records excluding soft-deleted/rejected items', 'COUNT(ar) WHERE status <> REJECTED', 'Active archive records in scope', NULL, 'COUNT'),
    ('archive.published_records', 'ARCHIVE', 'Published Archive Records', 'Archive records in PUBLISHED lifecycle status', 'COUNT(ar) WHERE status = PUBLISHED', 'Published records in scope', NULL, 'COUNT'),
    ('archive.publication_rate', 'ARCHIVE', 'Archive Publication Rate', 'Percentage of eligible active records that are published', '(Published / Eligible Active) * 100', 'Published records', 'Eligible non-deleted active records', 'PERCENT'),
    ('media.processing_success_rate', 'MEDIA', 'Media Processing Success Rate', 'Percentage of terminal media jobs completed successfully without double counting retries', '(Completed Jobs / (Completed + Failed)) * 100', 'Completed processing jobs', 'Terminal completed + failed jobs', 'PERCENT'),
    ('language.translation_coverage', 'LANGUAGE', 'Approved Translation Coverage', 'Percentage of eligible transcribed records with an approved translation preserving dialects', '(Approved Translations / Eligible Records Requiring Translation) * 100', 'Records with approved translation', 'Eligible transcribed records', 'PERCENT'),
    ('community.contribution_approval_rate', 'COMMUNITY', 'Contribution Approval Rate', 'Percentage of reviewed contributions approved (pending contributions excluded)', '(Approved Contributions / Reviewed Contributions) * 100', 'Approved contributions', 'Approved + Rejected contributions', 'PERCENT'),
    ('discovery.citation_validity_rate', 'DISCOVERY', 'AI Citation Validity Rate', 'Percentage of evaluated AI citations referencing valid authorized archival evidence', '(Validated Authorized Citations / Citations Evaluated) * 100', 'Validated authorized citations', 'Total citations evaluated', 'PERCENT')
ON CONFLICT (metric_key) DO NOTHING;

CREATE TABLE IF NOT EXISTS analytics_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id VARCHAR(180) NOT NULL UNIQUE,
    event_type VARCHAR(60) NOT NULL,
    organization_id UUID REFERENCES organizations(id) ON DELETE SET NULL,
    archive_record_id UUID REFERENCES archive_records(id) ON DELETE SET NULL,
    actor_id UUID REFERENCES users(id) ON DELETE SET NULL,
    session_id VARCHAR(120),
    source VARCHAR(30) NOT NULL DEFAULT 'WEB',
    schema_version INTEGER NOT NULL DEFAULT 1,
    occurred_at TIMESTAMPTZ NOT NULL,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    retention_until TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_analytics_events_type_time ON analytics_events (event_type, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_analytics_events_org_time ON analytics_events (organization_id, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_analytics_events_record ON analytics_events (archive_record_id, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_analytics_events_retention ON analytics_events (retention_until);

CREATE TABLE IF NOT EXISTS analytics_snapshots (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID REFERENCES organizations(id) ON DELETE CASCADE,
    scope_type VARCHAR(30) NOT NULL CHECK (scope_type IN ('ORGANIZATION', 'PLATFORM', 'PUBLIC')),
    metric_key VARCHAR(120) NOT NULL,
    period_type VARCHAR(20) NOT NULL CHECK (period_type IN ('DAILY', 'MONTHLY')),
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    dimension_type VARCHAR(60) NOT NULL DEFAULT 'ALL',
    dimension_value VARCHAR(180) NOT NULL DEFAULT 'ALL',
    metric_value NUMERIC(18, 4),
    sample_count BIGINT NOT NULL DEFAULT 0,
    calculated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    calculation_version INTEGER NOT NULL DEFAULT 1
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_analytics_snapshot_key
    ON analytics_snapshots (
        COALESCE(organization_id, '00000000-0000-0000-0000-000000000000'::uuid),
        scope_type, metric_key, period_type, period_start, dimension_type, dimension_value
    );
CREATE INDEX IF NOT EXISTS idx_analytics_snapshots_lookup
    ON analytics_snapshots (scope_type, organization_id, period_type, period_start);

CREATE TABLE IF NOT EXISTS analytics_aggregation_jobs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_type VARCHAR(40) NOT NULL,
    period_type VARCHAR(20) NOT NULL CHECK (period_type IN ('DAILY', 'MONTHLY')),
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    status VARCHAR(30) NOT NULL CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'FAILED')),
    snapshots_written INTEGER NOT NULL DEFAULT 0,
    error_message TEXT,
    requested_by UUID REFERENCES users(id) ON DELETE SET NULL,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS analytics_report_jobs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID REFERENCES organizations(id) ON DELETE CASCADE,
    requester_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    scope_type VARCHAR(30) NOT NULL CHECK (scope_type IN ('ORGANIZATION', 'PLATFORM', 'PUBLIC')),
    template_code VARCHAR(60) NOT NULL,
    format VARCHAR(10) NOT NULL CHECK (format IN ('CSV', 'PDF')),
    status VARCHAR(30) NOT NULL CHECK (status IN ('REQUESTED', 'VALIDATING', 'QUEUED', 'GENERATING', 'COMPLETED', 'FAILED', 'EXPIRED')),
    filter_state JSONB NOT NULL DEFAULT '{}'::jsonb,
    row_count INTEGER NOT NULL DEFAULT 0,
    error_message TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_analytics_report_jobs_req ON analytics_report_jobs (requester_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_analytics_report_jobs_org ON analytics_report_jobs (organization_id, created_at DESC);

CREATE TABLE IF NOT EXISTS analytics_report_files (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    report_job_id UUID NOT NULL UNIQUE REFERENCES analytics_report_jobs(id) ON DELETE CASCADE,
    filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    byte_size BIGINT NOT NULL,
    checksum_sha256 VARCHAR(64) NOT NULL,
    storage_backend VARCHAR(30) NOT NULL DEFAULT 'DB_INLINE',
    storage_key VARCHAR(500),
    payload_bytes BYTEA,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE IF NOT EXISTS analytics_user_preferences (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    session_analytics_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    returning_visitor_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS analytics_export_audit (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    report_job_id UUID NOT NULL,
    organization_id UUID,
    actor_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    action VARCHAR(30) NOT NULL CHECK (action IN ('CREATED', 'DOWNLOADED', 'EXPIRED', 'DELETED')),
    filter_state JSONB NOT NULL DEFAULT '{}'::jsonb,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_analytics_export_audit_job ON analytics_export_audit (report_job_id, occurred_at DESC);

CREATE TABLE IF NOT EXISTS analytics_feedback_metrics (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID REFERENCES organizations(id) ON DELETE CASCADE,
    period_date DATE NOT NULL,
    feedback_target VARCHAR(30) NOT NULL CHECK (feedback_target IN ('SEARCH', 'AI_ANSWER')),
    helpful_count INTEGER NOT NULL DEFAULT 0,
    partial_count INTEGER NOT NULL DEFAULT 0,
    not_helpful_count INTEGER NOT NULL DEFAULT 0,
    avg_retrieval_ms DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    avg_generation_ms DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS analytics_retention_policies (
    data_category VARCHAR(60) PRIMARY KEY,
    retention_days INTEGER NOT NULL CHECK (retention_days > 0),
    rationale TEXT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO analytics_retention_policies (data_category, retention_days, rationale) VALUES
    ('RAW_EVENTS', 90, 'Minimize raw operational event retention after daily/monthly snapshot aggregation'),
    ('DAILY_SNAPSHOTS', 730, 'Preserve 2-year daily preservation and cultural trend comparisons'),
    ('MONTHLY_SNAPSHOTS', 1825, 'Long-term institutional preservation trend tracking'),
    ('REPORT_FILES', 7, 'Expire temporary downloadable CSV/PDF exports after 7 days'),
    ('EXPORT_AUDIT', 2555, 'Retain export audit trail according to institutional compliance defaults')
ON CONFLICT (data_category) DO NOTHING;
