-- EchoArchive Production Security, Performance, Reliability & Governance
-- Database Migration V37: Composite Query Performance Indexes Across Hot Paths

CREATE INDEX IF NOT EXISTS idx_archive_records_org_status_vis_updated
    ON archive_records (organization_id, status, visibility, updated_at DESC);

CREATE INDEX IF NOT EXISTS idx_archive_records_org_period
    ON archive_records (organization_id, historical_period_id);

CREATE INDEX IF NOT EXISTS idx_archive_records_collection_status
    ON archive_records (collection_id, status);

CREATE INDEX IF NOT EXISTS idx_media_assets_org_record_status
    ON media_assets (organization_id, archive_record_id, status);

CREATE INDEX IF NOT EXISTS idx_processing_jobs_status_retry
    ON processing_jobs (status, next_retry_at);

CREATE INDEX IF NOT EXISTS idx_outbox_events_pub_created
    ON outbox_events (published, created_at);
