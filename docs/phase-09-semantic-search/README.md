# Phase 09 — Semantic Search, Knowledge Indexing & Intelligent Discovery

## Overview

Phase 09 adds a multilingual, permission-aware, provenance-preserving hybrid search engine inside the existing `echoarchive-api` modular monolith using **PostgreSQL full-text search (`tsvector` + `pg_trgm`)** and **pgvector (`vector` + partial HNSW cosine indexes)**.

## Architecture

```
Source Modules (Archive, Processing/PDF/Media, Transcription, Translation, Terminology, Verification)
        │
        ▼  KnowledgeSourceAdapters (6 source-specific adapters + ProvenanceLookupHelper)
IndexingEligibilityService (cultural rights, AI policy, visibility, approval gate)
        │  [ineligible -> excluded before chunking/embedding]
        ▼
UnicodeTextNormalizer (NFC, ZWNJ/ZWJ preserved, SHA-256 content hash)
        │
        ▼
SourceAwareSemanticChunker (paragraphs, PDF pages, audio/video windows, segments, terms, claims)
        │
        ▼
EmbeddingProviderRegistry -> LocalHttpEmbeddingProvider (Ollama/TEI) / LocalFeatureHashEmbeddingProvider
        │
        ▼
PostgreSQL + pgvector (search_index_versions, knowledge_documents, knowledge_chunks, chunk_embeddings)
        │
        ▼
HybridSearchService (Default HYBRID = FTS + pgvector cosine -> RRF k=60 -> deduplication -> grouping)
  └── SearchPermissionSqlHelper (live org/collection/record/policy enforcement & instant revocation)
```

## Local Setup

1. Start infrastructure (PostgreSQL with pgvector + PostGIS, Redis, Kafka, MinIO, Keycloak):
   ```bash
   docker compose -f infrastructure/compose/docker-compose.yml up -d
   ```
2. Optional neural local embedding runtime (Ollama):
   ```bash
   docker compose -f infrastructure/compose/docker-compose.yml --profile ai up -d ollama
   docker exec -it echoarchive-ollama ollama pull nomic-embed-text
   ```
3. Run backend API:
   ```bash
   cd apps/backend/echoarchive-api
   mvn spring-boot:run -Dspring-boot.run.profiles=local
   ```
4. Offline/test profile uses `search.embedding.active-provider=feature-hash-local` (384 dimensions) automatically when no Ollama/TEI daemon is running.
