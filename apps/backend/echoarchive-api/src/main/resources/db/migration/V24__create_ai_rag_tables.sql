-- EchoArchive Phase 10 - AI-Powered Cultural Discovery & Retrieval-Augmented Generation (RAG)
-- Database Migration V24: Conversations, Messages, Evidence Snapshots, Claims, Citations, Feedback, Telemetry & Evaluations

CREATE TABLE IF NOT EXISTS ai_conversations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    organization_id UUID REFERENCES organizations(id) ON DELETE SET NULL,
    title VARCHAR(200) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'ARCHIVED', 'DELETED')),
    preferred_language VARCHAR(20) NOT NULL DEFAULT 'en',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ai_conversations_user_updated
    ON ai_conversations (user_id, updated_at DESC);
CREATE INDEX IF NOT EXISTS idx_ai_conversations_org
    ON ai_conversations (organization_id);
CREATE INDEX IF NOT EXISTS idx_ai_conversations_status
    ON ai_conversations (status);

CREATE TABLE IF NOT EXISTS ai_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    conversation_id UUID NOT NULL REFERENCES ai_conversations(id) ON DELETE CASCADE,
    parent_message_id UUID REFERENCES ai_messages(id) ON DELETE SET NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('USER', 'ASSISTANT')),
    content TEXT NOT NULL,
    language_code VARCHAR(20) NOT NULL DEFAULT 'en',
    answer_status VARCHAR(40)
        CHECK (answer_status IS NULL OR answer_status IN (
            'SUPPORTED', 'PARTIAL', 'INSUFFICIENT_EVIDENCE', 'CONFLICTING_SOURCES', 'RESTRICTED', 'FAILED'
        )),
    model_provider VARCHAR(80),
    model_name VARCHAR(150),
    prompt_version VARCHAR(80),
    token_usage JSONB NOT NULL DEFAULT '{}'::jsonb,
    idempotency_key VARCHAR(255),
    limitations JSONB NOT NULL DEFAULT '[]'::jsonb,
    follow_up_suggestions JSONB NOT NULL DEFAULT '[]'::jsonb,
    is_translated_answer BOOLEAN NOT NULL DEFAULT FALSE,
    correlation_id VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ai_messages_conversation_created
    ON ai_messages (conversation_id, created_at ASC);
CREATE UNIQUE INDEX IF NOT EXISTS uq_ai_messages_conv_idempotency
    ON ai_messages (conversation_id, idempotency_key)
    WHERE idempotency_key IS NOT NULL AND role = 'USER';

-- Evidence snapshots record metadata, exact indexed source version, and SHA-256 hash
-- without storing redundant copies of restricted archive text.
CREATE TABLE IF NOT EXISTS ai_evidence_snapshots (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    message_id UUID NOT NULL REFERENCES ai_messages(id) ON DELETE CASCADE,
    knowledge_document_id UUID REFERENCES knowledge_documents(id) ON DELETE SET NULL,
    knowledge_chunk_id UUID NOT NULL REFERENCES knowledge_chunks(id) ON DELETE CASCADE,
    archive_record_id UUID REFERENCES archive_records(id) ON DELETE SET NULL,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    source_type VARCHAR(50) NOT NULL,
    source_id UUID NOT NULL,
    source_version INTEGER NOT NULL DEFAULT 1,
    language_code VARCHAR(20) NOT NULL,
    title VARCHAR(500),
    source_reference JSONB NOT NULL DEFAULT '{}'::jsonb,
    provenance_summary JSONB NOT NULL DEFAULT '{}'::jsonb,
    evidence_hash VARCHAR(128) NOT NULL,
    retrieval_rank INTEGER NOT NULL CHECK (retrieval_rank >= 1),
    retrieval_score DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    is_translated_source BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_ai_evidence_msg_chunk UNIQUE (message_id, knowledge_chunk_id)
);

CREATE INDEX IF NOT EXISTS idx_ai_evidence_message ON ai_evidence_snapshots (message_id);
CREATE INDEX IF NOT EXISTS idx_ai_evidence_chunk ON ai_evidence_snapshots (knowledge_chunk_id);
CREATE INDEX IF NOT EXISTS idx_ai_evidence_source ON ai_evidence_snapshots (source_type, source_id);

CREATE TABLE IF NOT EXISTS ai_claims (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    message_id UUID NOT NULL REFERENCES ai_messages(id) ON DELETE CASCADE,
    claim_key VARCHAR(80) NOT NULL,
    claim_text TEXT NOT NULL,
    grounding_status VARCHAR(30) NOT NULL
        CHECK (grounding_status IN ('SUPPORTED', 'PARTIAL', 'UNSUPPORTED')),
    confidence DOUBLE PRECISION,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_ai_claim_msg_key UNIQUE (message_id, claim_key)
);

CREATE INDEX IF NOT EXISTS idx_ai_claims_message ON ai_claims (message_id);

CREATE TABLE IF NOT EXISTS ai_claim_evidence (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    claim_id UUID NOT NULL REFERENCES ai_claims(id) ON DELETE CASCADE,
    evidence_snapshot_id UUID NOT NULL REFERENCES ai_evidence_snapshots(id) ON DELETE CASCADE,
    relationship VARCHAR(30) NOT NULL DEFAULT 'SUPPORTS'
        CHECK (relationship IN ('SUPPORTS', 'CONTRADICTS', 'CONTEXTUALIZES')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_ai_claim_evidence UNIQUE (claim_id, evidence_snapshot_id)
);

CREATE TABLE IF NOT EXISTS ai_citations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    message_id UUID NOT NULL REFERENCES ai_messages(id) ON DELETE CASCADE,
    evidence_snapshot_id UUID NOT NULL REFERENCES ai_evidence_snapshots(id) ON DELETE CASCADE,
    citation_key VARCHAR(80) NOT NULL,
    archive_record_id UUID REFERENCES archive_records(id) ON DELETE SET NULL,
    knowledge_chunk_id UUID REFERENCES knowledge_chunks(id) ON DELETE SET NULL,
    source_type VARCHAR(50) NOT NULL,
    source_id UUID NOT NULL,
    source_version INTEGER NOT NULL DEFAULT 1,
    title VARCHAR(500),
    language_code VARCHAR(20) NOT NULL,
    source_reference JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_ai_citation_msg_key UNIQUE (message_id, citation_key)
);

CREATE INDEX IF NOT EXISTS idx_ai_citations_message ON ai_citations (message_id);

CREATE TABLE IF NOT EXISTS ai_feedback (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    message_id UUID NOT NULL REFERENCES ai_messages(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    rating VARCHAR(30) NOT NULL CHECK (rating IN ('HELPFUL', 'PARTIAL', 'NOT_HELPFUL')),
    reason VARCHAR(100),
    comment TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_ai_feedback_msg_user UNIQUE (message_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_ai_feedback_message ON ai_feedback (message_id);

CREATE TABLE IF NOT EXISTS ai_generation_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    conversation_id UUID REFERENCES ai_conversations(id) ON DELETE SET NULL,
    message_id UUID REFERENCES ai_messages(id) ON DELETE SET NULL,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    organization_id UUID REFERENCES organizations(id) ON DELETE SET NULL,
    provider VARCHAR(80) NOT NULL,
    model_name VARCHAR(150) NOT NULL,
    prompt_version VARCHAR(80) NOT NULL,
    retrieval_duration_ms BIGINT NOT NULL DEFAULT 0,
    generation_duration_ms BIGINT NOT NULL DEFAULT 0,
    validation_duration_ms BIGINT NOT NULL DEFAULT 0,
    input_tokens INTEGER NOT NULL DEFAULT 0,
    output_tokens INTEGER NOT NULL DEFAULT 0,
    evidence_count INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(30) NOT NULL,
    error_code VARCHAR(80),
    correlation_id VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ai_gen_events_created ON ai_generation_events (created_at DESC);
CREATE INDEX IF NOT EXISTS idx_ai_gen_events_user ON ai_generation_events (user_id, created_at DESC);

CREATE TABLE IF NOT EXISTS ai_evaluations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dataset_version VARCHAR(50) NOT NULL,
    provider VARCHAR(80) NOT NULL,
    model_name VARCHAR(150) NOT NULL,
    query_count INTEGER NOT NULL,
    groundedness_score DOUBLE PRECISION NOT NULL,
    citation_precision DOUBLE PRECISION NOT NULL,
    citation_coverage DOUBLE PRECISION NOT NULL,
    abstention_accuracy DOUBLE PRECISION NOT NULL,
    permission_leakage_count INTEGER NOT NULL DEFAULT 0,
    avg_latency_ms DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    details JSONB NOT NULL DEFAULT '{}'::jsonb,
    evaluated_by UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
