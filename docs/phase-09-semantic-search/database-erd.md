# Phase 09 Database ERD & Schema Reference

## Entity Relationship Diagram

```mermaid
erDiagram
    search_index_versions ||--o{ knowledge_documents : "scopes"
    search_index_versions ||--o{ knowledge_chunks : "scopes"
    search_index_versions ||--o{ chunk_embeddings : "scopes"
    search_index_versions ||--o{ search_indexing_jobs : "targets"
    knowledge_documents ||--o{ knowledge_chunks : "contains"
    knowledge_chunks ||--|| chunk_embeddings : "embeds"
    organizations ||--o{ search_source_policies : "governs"
    archive_records ||--o{ knowledge_documents : "sources"

    search_index_versions {
        uuid id PK
        int version_number UK
        varchar embedding_provider
        varchar embedding_model
        varchar embedding_model_version
        int embedding_dimension
        varchar status
    }

    search_source_policies {
        uuid id PK
        varchar source_type
        uuid source_id
        boolean ai_indexing_allowed
        boolean public_search_allowed
        varchar cultural_sensitivity
    }

    knowledge_documents {
        uuid id PK
        uuid index_version_id FK
        varchar source_type
        uuid source_id
        int source_version
        char content_hash
        varchar eligibility_status
    }

    knowledge_chunks {
        uuid id PK
        uuid document_id FK
        varchar chunk_type
        int page_number
        bigint start_time_ms
        bigint end_time_ms
        tsvector search_tsv
        jsonb provenance_summary
    }

    chunk_embeddings {
        uuid id PK
        uuid chunk_id FK
        uuid index_version_id FK
        int embedding_dimension
        vector embedding
    }
```

## Indexing & Integrity Rules

- **Single Active Index:** Partial unique index `uq_search_index_active` on `search_index_versions(status) WHERE status = 'ACTIVE'` ensures atomic blue/green swaps without downtime.
- **Dimension-Safe ANN Indexes:** Partial expression HNSW indexes (`WHERE embedding_dimension IN (384, 768, 1024)`) allow model migrations across index versions while never mixing vector dimensions within a query.
- **Multilingual Full-Text:** Generated `search_tsv` column uses `'simple'` dictionary (`to_tsvector('simple', ...)`) plus `pg_trgm` GIN indexes so Devanagari, Tamil, Urdu, and Latin scripts tokenize cleanly without English stemmer corruption.
