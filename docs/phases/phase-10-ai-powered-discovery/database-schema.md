# Phase 10 Database Schema (Migrations V24–V25)

Migrations in `apps/backend/echoarchive-api/src/main/resources/db/migration/`:
- [V24__create_ai_rag_tables.sql](../../../apps/backend/echoarchive-api/src/main/resources/db/migration/V24__create_ai_rag_tables.sql)
- [V25__add_ai_permissions.sql](../../../apps/backend/echoarchive-api/src/main/resources/db/migration/V25__add_ai_permissions.sql)

## Tables
- `ai_conversations` (`id`, `user_id -> users`, `organization_id -> organizations`, `title`, `status`, `preferred_language`, `created_at`, `updated_at`)
- `ai_messages` (`id`, `conversation_id`, `parent_message_id`, `role`, `content`, `language_code`, `answer_status`, `model_provider`, `model_name`, `prompt_version`, `token_usage`, `idempotency_key`, `limitations`, `follow_up_suggestions`, `is_translated_answer`, `correlation_id`, `created_at`)
- `ai_evidence_snapshots` (references `knowledge_documents` & `knowledge_chunks`, stores `source_version`, `source_reference`, `provenance_summary`, and SHA-256 `evidence_hash` without duplicating full restricted archive text)
- `ai_claims` (`claim_key`, `claim_text`, `grounding_status`, `confidence`)
- `ai_claim_evidence` (`claim_id`, `evidence_snapshot_id`, `relationship` in `SUPPORTS|CONTRADICTS|CONTEXTUALIZES`)
- `ai_citations` (verified citation links with `citation_key`, `evidence_snapshot_id`, `source_reference`)
- `ai_feedback` (`message_id`, `user_id`, `rating`, `reason`, `comment`)
- `ai_generation_events` (durations, token usage, evidence count, status, error code, correlation ID)
- `ai_evaluations` (dataset version, groundedness, citation precision/coverage, abstention accuracy, permission leakage count)
