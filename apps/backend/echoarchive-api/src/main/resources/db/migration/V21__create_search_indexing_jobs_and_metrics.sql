-- EchoArchive Phase 09 - Semantic Search, Knowledge Indexing & Intelligent Discovery
-- Database Migration V21: Indexing Jobs, Search Query Audit & Quality Evaluation Tables

CREATE TABLE IF NOT EXISTS search_indexing_jobs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    idempotency_key VARCHAR(255) NOT NULL UNIQUE,
    index_version_id UUID REFERENCES search_index_versions(id) ON DELETE SET NULL,
    job_type VARCHAR(40) NOT NULL
        CHECK (job_type IN ('FULL_REINDEX', 'INCREMENTAL_SOURCE', 'PERMISSION_SYNC', 'MODEL_MIGRATION')),
    source_type VARCHAR(50),
    source_id UUID,
    organization_id UUID REFERENCES organizations(id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL DEFAULT 'QUEUED'
        CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'FAILED', 'RETRY_WAIT', 'SKIPPED')),
    attempt_count INTEGER NOT NULL DEFAULT 0 CHECK (attempt_count >= 0),
    max_attempts INTEGER NOT NULL DEFAULT 3 CHECK (max_attempts >= 1),
    next_retry_at TIMESTAMPTZ,
    total_documents INTEGER NOT NULL DEFAULT 0,
    processed_documents INTEGER NOT NULL DEFAULT 0,
    skipped_documents INTEGER NOT NULL DEFAULT 0,
    failed_documents INTEGER NOT NULL DEFAULT 0,
    error_message TEXT,
    requested_by UUID REFERENCES users(id),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_search_indexing_jobs_status ON search_indexing_jobs(status);
CREATE INDEX IF NOT EXISTS idx_search_indexing_jobs_org ON search_indexing_jobs(organization_id);
CREATE INDEX IF NOT EXISTS idx_search_indexing_jobs_source ON search_indexing_jobs(source_type, source_id);
CREATE INDEX IF NOT EXISTS idx_search_indexing_jobs_next_retry ON search_indexing_jobs(next_retry_at);

CREATE TABLE IF NOT EXISTS search_query_audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id),
    organization_id UUID REFERENCES organizations(id),
    query_text VARCHAR(1000) NOT NULL,
    search_mode VARCHAR(20) NOT NULL,
    language_filter VARCHAR(100),
    result_count INTEGER NOT NULL DEFAULT 0,
    latency_ms BIGINT NOT NULL DEFAULT 0,
    index_version_id UUID REFERENCES search_index_versions(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_search_query_audit_user ON search_query_audit_logs(user_id);
CREATE INDEX IF NOT EXISTS idx_search_query_audit_created ON search_query_audit_logs(created_at DESC);

CREATE TABLE IF NOT EXISTS search_quality_evaluations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    index_version_id UUID REFERENCES search_index_versions(id) ON DELETE SET NULL,
    dataset_version VARCHAR(50) NOT NULL,
    search_mode VARCHAR(20) NOT NULL,
    k_value INTEGER NOT NULL DEFAULT 5,
    precision_at_k DOUBLE PRECISION NOT NULL,
    recall_at_k DOUBLE PRECISION NOT NULL,
    mrr DOUBLE PRECISION NOT NULL,
    ndcg_at_k DOUBLE PRECISION NOT NULL,
    query_count INTEGER NOT NULL,
    details JSONB NOT NULL DEFAULT '{}'::jsonb,
    evaluated_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_search_quality_eval_version ON search_quality_evaluations(index_version_id);
