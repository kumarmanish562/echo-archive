# Event Catalog & Data Minimization

Contract: [contracts/events/analytics-events.json](../../contracts/events/analytics-events.json).
- Allowed event types: `ARCHIVE_RECORD_CREATED`, `ARCHIVE_RECORD_PUBLISHED`, `ARCHIVE_RECORD_VIEWED`, `MEDIA_ASSET_UPLOADED`, `MEDIA_PROCESSING_COMPLETED`, `MEDIA_PROCESSING_FAILED`, `TRANSCRIPTION_APPROVED`, `TRANSLATION_APPROVED`, `COMMUNITY_CONTRIBUTION_SUBMITTED`, `COMMUNITY_CONTRIBUTION_APPROVED`, `COMMUNITY_DISCUSSION_CREATED`, `SEARCH_PERFORMED`, `SEARCH_FEEDBACK_SUBMITTED`, `AI_QUESTION_SUBMITTED`, `AI_ANSWER_FEEDBACK_SUBMITTED`, `SOURCE_OPENED`, `REPORT_GENERATED`.
- Idempotent ingestion on `eventId` (`UNIQUE`) and Kafka `processed_messages`.
- `AnalyticsEventService` strips private/forbidden keys (`queryText`, `questionText`, `prompt`, `comment`, `content`, `ipAddress`, `email`, `latitude`, `longitude`, `coordinates`) and applies configurable `retention_until` (`ECHO_ANALYTICS_EVENT_RETENTION_DAYS=90`).
