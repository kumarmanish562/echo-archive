-- EchoArchive Phase 09 - Semantic Search, Knowledge Indexing & Intelligent Discovery
-- Database Migration V20: Create Search Index, Knowledge Document, Chunk, Policy & pgvector Embedding Tables

CREATE EXTENSION IF NOT EXISTS vector;
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- Versioned search index registry (supports safe blue/green index rebuilds & atomic activation)
CREATE TABLE IF NOT EXISTS search_index_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    version_number INTEGER NOT NULL UNIQUE,
    index_name VARCHAR(120) NOT NULL,
    normalizer_version VARCHAR(50) NOT NULL,
    chunker_version VARCHAR(50) NOT NULL,
    embedding_provider VARCHAR(80) NOT NULL,
    embedding_model VARCHAR(120) NOT NULL,
    embedding_model_version VARCHAR(50) NOT NULL,
    embedding_dimension INTEGER NOT NULL CHECK (embedding_dimension > 0),
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'BUILDING', 'VALIDATED', 'ACTIVE', 'RETIRED', 'FAILED')),
    document_count BIGINT NOT NULL DEFAULT 0,
    chunk_count BIGINT NOT NULL DEFAULT 0,
    validation_report JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    validated_at TIMESTAMPTZ,
    activated_at TIMESTAMPTZ,
    retired_at TIMESTAMPTZ
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_search_index_active
    ON search_index_versions ((status))
    WHERE status = 'ACTIVE';

CREATE INDEX IF NOT EXISTS idx_search_index_versions_status ON search_index_versions(status);

-- Cultural rights & AI indexing eligibility policy per source
CREATE TABLE IF NOT EXISTS search_source_policies (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_type VARCHAR(50) NOT NULL,
    source_id UUID NOT NULL,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    archive_record_id UUID REFERENCES archive_records(id) ON DELETE CASCADE,
    collection_id UUID REFERENCES collections(id) ON DELETE CASCADE,
    ai_indexing_allowed BOOLEAN NOT NULL DEFAULT TRUE,
    public_search_allowed BOOLEAN NOT NULL DEFAULT TRUE,
    cultural_sensitivity VARCHAR(40) NOT NULL DEFAULT 'STANDARD'
        CHECK (cultural_sensitivity IN ('STANDARD', 'COMMUNITY_ONLY', 'SACRED_RESTRICTED', 'CONFIDENTIAL')),
    restriction_reason TEXT,
    updated_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_search_source_policy UNIQUE (source_type, source_id)
);

CREATE INDEX IF NOT EXISTS idx_search_source_policies_org ON search_source_policies(organization_id);
CREATE INDEX IF NOT EXISTS idx_search_source_policies_record ON search_source_policies(archive_record_id);
CREATE INDEX IF NOT EXISTS idx_search_source_policies_collection ON search_source_policies(collection_id);
CREATE INDEX IF NOT EXISTS idx_search_source_policies_flags ON search_source_policies(ai_indexing_allowed, public_search_allowed);

-- Normalized knowledge documents extracted from eligible sources
CREATE TABLE IF NOT EXISTS knowledge_documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    index_version_id UUID NOT NULL REFERENCES search_index_versions(id) ON DELETE CASCADE,
    source_type VARCHAR(50) NOT NULL,
    source_id UUID NOT NULL,
    source_version INTEGER NOT NULL DEFAULT 1,
    archive_record_id UUID REFERENCES archive_records(id) ON DELETE CASCADE,
    collection_id UUID REFERENCES collections(id) ON DELETE CASCADE,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    category_id UUID REFERENCES archive_categories(id),
    language_code VARCHAR(20) NOT NULL,
    title VARCHAR(500) NOT NULL,
    normalized_title VARCHAR(500) NOT NULL,
    raw_content TEXT NOT NULL,
    normalized_content TEXT NOT NULL,
    content_hash CHAR(64) NOT NULL,
    normalizer_version VARCHAR(50) NOT NULL,
    visibility VARCHAR(30) NOT NULL DEFAULT 'ORGANIZATION',
    source_status VARCHAR(40) NOT NULL,
    eligibility_status VARCHAR(40) NOT NULL DEFAULT 'ELIGIBLE'
        CHECK (eligibility_status IN ('ELIGIBLE', 'EXCLUDED_POLICY', 'EXCLUDED_VISIBILITY', 'EXCLUDED_STATUS', 'EXCLUDED_CULTURAL_RIGHTS')),
    provenance_summary JSONB NOT NULL DEFAULT '{}'::jsonb,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_knowledge_doc_version_source UNIQUE (index_version_id, source_type, source_id)
);

CREATE INDEX IF NOT EXISTS idx_knowledge_docs_version_org ON knowledge_documents(index_version_id, organization_id);
CREATE INDEX IF NOT EXISTS idx_knowledge_docs_record ON knowledge_documents(archive_record_id);
CREATE INDEX IF NOT EXISTS idx_knowledge_docs_source ON knowledge_documents(source_type, source_id);
CREATE INDEX IF NOT EXISTS idx_knowledge_docs_hash ON knowledge_documents(content_hash);

-- Source-aware semantic chunks with full-text tsvector and provenance/anchor references
CREATE TABLE IF NOT EXISTS knowledge_chunks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    index_version_id UUID NOT NULL REFERENCES search_index_versions(id) ON DELETE CASCADE,
    document_id UUID NOT NULL REFERENCES knowledge_documents(id) ON DELETE CASCADE,
    source_type VARCHAR(50) NOT NULL,
    source_id UUID NOT NULL,
    source_version INTEGER NOT NULL DEFAULT 1,
    archive_record_id UUID REFERENCES archive_records(id) ON DELETE CASCADE,
    collection_id UUID REFERENCES collections(id) ON DELETE CASCADE,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    category_id UUID REFERENCES archive_categories(id),
    language_code VARCHAR(20) NOT NULL,
    chunk_index INTEGER NOT NULL CHECK (chunk_index >= 0),
    chunk_type VARCHAR(40) NOT NULL,
    title VARCHAR(500),
    original_excerpt TEXT NOT NULL,
    normalized_text TEXT NOT NULL,
    chunk_hash CHAR(64) NOT NULL,
    token_estimate INTEGER NOT NULL DEFAULT 0,
    page_number INTEGER,
    start_time_ms BIGINT,
    end_time_ms BIGINT,
    segment_id UUID,
    paragraph_index INTEGER,
    speaker_label VARCHAR(150),
    claim_id UUID,
    term_id UUID,
    provenance_summary JSONB NOT NULL DEFAULT '{}'::jsonb,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    search_tsv TSVECTOR GENERATED ALWAYS AS (
        to_tsvector('simple', COALESCE(title, '') || ' ' || normalized_text)
    ) STORED,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_knowledge_chunk_doc_idx UNIQUE (document_id, chunk_index)
);

CREATE INDEX IF NOT EXISTS idx_knowledge_chunks_tsv ON knowledge_chunks USING GIN (search_tsv);
CREATE INDEX IF NOT EXISTS idx_knowledge_chunks_trgm ON knowledge_chunks USING GIN (normalized_text gin_trgm_ops);
CREATE INDEX IF NOT EXISTS idx_knowledge_chunks_title_trgm ON knowledge_chunks USING GIN (title gin_trgm_ops);
CREATE INDEX IF NOT EXISTS idx_knowledge_chunks_ver_org_lang ON knowledge_chunks(index_version_id, organization_id, language_code);
CREATE INDEX IF NOT EXISTS idx_knowledge_chunks_record ON knowledge_chunks(archive_record_id);
CREATE INDEX IF NOT EXISTS idx_knowledge_chunks_collection ON knowledge_chunks(collection_id);
CREATE INDEX IF NOT EXISTS idx_knowledge_chunks_category ON knowledge_chunks(category_id);
CREATE INDEX IF NOT EXISTS idx_knowledge_chunks_source ON knowledge_chunks(source_type, source_id);
CREATE INDEX IF NOT EXISTS idx_knowledge_chunks_hash ON knowledge_chunks(chunk_hash);

-- pgvector embeddings isolated by index_version_id and validated against model/dimension
CREATE TABLE IF NOT EXISTS chunk_embeddings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    chunk_id UUID NOT NULL REFERENCES knowledge_chunks(id) ON DELETE CASCADE,
    index_version_id UUID NOT NULL REFERENCES search_index_versions(id) ON DELETE CASCADE,
    embedding_provider VARCHAR(80) NOT NULL,
    embedding_model VARCHAR(120) NOT NULL,
    embedding_model_version VARCHAR(50) NOT NULL,
    embedding_dimension INTEGER NOT NULL CHECK (embedding_dimension > 0),
    embedding VECTOR NOT NULL,
    generation_metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_chunk_embedding_version UNIQUE (chunk_id, index_version_id)
);

CREATE INDEX IF NOT EXISTS idx_chunk_embeddings_version_model
    ON chunk_embeddings(index_version_id, embedding_model, embedding_model_version, embedding_dimension);

CREATE INDEX IF NOT EXISTS idx_chunk_embeddings_hnsw_384
    ON chunk_embeddings USING hnsw ((embedding::vector(384)) vector_cosine_ops)
    WHERE embedding_dimension = 384;

CREATE INDEX IF NOT EXISTS idx_chunk_embeddings_hnsw_768
    ON chunk_embeddings USING hnsw ((embedding::vector(768)) vector_cosine_ops)
    WHERE embedding_dimension = 768;

CREATE INDEX IF NOT EXISTS idx_chunk_embeddings_hnsw_1024
    ON chunk_embeddings USING hnsw ((embedding::vector(1024)) vector_cosine_ops)
    WHERE embedding_dimension = 1024;
