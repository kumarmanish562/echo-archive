-- Create processing jobs table
CREATE TABLE IF NOT EXISTS processing_jobs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL,
    media_asset_id UUID NOT NULL,
    processing_type VARCHAR(50) NOT NULL,
    processor_version VARCHAR(50) DEFAULT '1.0.0',
    status VARCHAR(30) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'FAILED', 'CANCELLED', 'RETRY_WAIT', 'REVIEW_PENDING', 'APPROVED', 'REJECTED')),
    priority INTEGER DEFAULT 5 CHECK (priority >= 1 AND priority <= 10),
    attempt_count INTEGER NOT NULL DEFAULT 0 CHECK (attempt_count >= 0),
    max_attempts INTEGER NOT NULL DEFAULT 5 CHECK (max_attempts >= 1),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    next_retry_at TIMESTAMPTZ,
    error_code VARCHAR(100),
    error_message TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 1
);

-- Create processing results table
CREATE TABLE IF NOT EXISTS processing_results (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_id UUID NOT NULL REFERENCES processing_jobs(id) ON DELETE CASCADE,
    media_asset_id UUID NOT NULL,
    result_type VARCHAR(50) NOT NULL,
    result_version INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(30) NOT NULL DEFAULT 'REVIEW_PENDING' CHECK (status IN ('REVIEW_PENDING', 'APPROVED', 'REJECTED')),
    content_json JSONB,
    text_content TEXT,
    metadata JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create processing artifacts table
CREATE TABLE IF NOT EXISTS processing_artifacts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_id UUID NOT NULL REFERENCES processing_jobs(id) ON DELETE CASCADE,
    source_asset_id UUID NOT NULL,
    object_key VARCHAR(700) NOT NULL,
    artifact_type VARCHAR(50) NOT NULL,
    mime_type VARCHAR(150),
    file_size_bytes BIGINT,
    checksum_sha256 CHAR(64),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create processing events table
CREATE TABLE IF NOT EXISTS processing_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_id UUID NOT NULL REFERENCES processing_jobs(id) ON DELETE CASCADE,
    event_type VARCHAR(50) NOT NULL,
    previous_status VARCHAR(30),
    new_status VARCHAR(30),
    details TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create processed messages table (idempotency)
CREATE TABLE IF NOT EXISTS processed_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id VARCHAR(255) NOT NULL,
    consumer_name VARCHAR(255) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(event_id, consumer_name)
);

-- Create outbox table (transactional outbox pattern)
CREATE TABLE IF NOT EXISTS outbox_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_type VARCHAR(100) NOT NULL,
    payload TEXT NOT NULL,
    routing_key VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMPTZ,
    published BOOLEAN NOT NULL DEFAULT FALSE
);

-- Create indexes for performance
CREATE INDEX IF NOT EXISTS idx_processing_jobs_organization ON processing_jobs(organization_id);
CREATE INDEX IF NOT EXISTS idx_processing_jobs_media_asset ON processing_jobs(media_asset_id);
CREATE INDEX IF NOT EXISTS idx_processing_jobs_status ON processing_jobs(status);
CREATE INDEX IF NOT EXISTS idx_processing_jobs_priority ON processing_jobs(priority);
CREATE INDEX IF NOT EXISTS idx_processing_jobs_next_retry ON processing_jobs(next_retry_at);
CREATE INDEX IF NOT EXISTS idx_processing_jobs_created ON processing_jobs(created_at);
CREATE INDEX IF NOT EXISTS idx_processing_results_job ON processing_results(job_id);
CREATE INDEX IF NOT EXISTS idx_processing_results_asset ON processing_results(media_asset_id);
CREATE INDEX IF NOT EXISTS idx_processing_results_status ON processing_results(status);
CREATE INDEX IF NOT EXISTS idx_processing_artifacts_job ON processing_artifacts(job_id);
CREATE INDEX IF NOT EXISTS idx_processing_artifacts_asset ON processing_artifacts(source_asset_id);
CREATE INDEX IF NOT EXISTS idx_processing_events_job ON processing_events(job_id);
CREATE INDEX IF NOT EXISTS idx_processed_messages_event ON processed_messages(event_id);
CREATE INDEX IF NOT EXISTS idx_outbox_events_published ON outbox_events(published);
CREATE INDEX IF NOT EXISTS idx_outbox_events_created ON outbox_events(created_at);
