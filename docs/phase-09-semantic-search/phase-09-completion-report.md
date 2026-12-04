# Phase 09 Completion Report — Semantic Search, Knowledge Indexing & Intelligent Discovery

## 1. Executive Summary

Phase 09 implements a multilingual, provenance-preserving, permission-enforced hybrid search engine inside the existing `echoarchive-api` modular monolith backed by **PostgreSQL Full-Text Search (`tsvector` `'simple'` + `pg_trgm` + `ts_headline`)** and **pgvector (`vector` + partial HNSW cosine indexes)**, together with React/TypeScript web views and React Native/Expo mobile screens.

## 2. Implemented Features

1. **Knowledge Document Pipeline & Source Adapters** (`com.echoarchive.search.infrastructure.adapter`):
   - `ArchiveDescriptionSourceAdapter` (`ARCHIVE_DESCRIPTION`)
   - `TranscriptionSegmentSourceAdapter` (`TRANSCRIPTION_SEGMENT`)
   - `TranslationSourceAdapter` (`TRANSLATION`)
   - `TerminologySourceAdapter` (`TERMINOLOGY_ENTRY`)
   - `VerificationAssessmentSourceAdapter` (`VERIFICATION_ASSESSMENT`)
   - `PdfProcessingSourceAdapter` (`PDF_DOCUMENT`)
   - `MediaTranscriptSourceAdapter` (`MEDIA_TRANSCRIPT`)
   - Every document retains `sourceId`, `sourceVersion`, `organizationId`, `languageCode`, and `ProvenanceSummary` via `ProvenanceLookupHelper`.
2. **Pre-Indexing Eligibility & Cultural Rights Enforcement** (`IndexingEligibilityService`):
   - Blocks non-publishable statuses (`DRAFT`, `SUBMITTED`, `IN_REVIEW`, `REJECTED`, `ARCHIVED`, `DELETED`), `PRIVATE`/confidential materials, unapproved transcriptions/translations/terminology, and sources denied by `search_source_policies` (`ai_indexing_allowed = false`, `SACRED_RESTRICTED`, `CONFIDENTIAL`) before normalization or chunking.
3. **Versioned Normalization & Source-Aware Chunking**:
   - `UnicodeTextNormalizer` (`unicode-nfc-v1`): NFC normalization preserving Indic/Arabic joiners (`U+200C`, `U+200D`), stripping BOM/invisible controls, normalizing smart quotes/dashes and CRLF/whitespace, and computing SHA-256 hashes while preserving `original_excerpt`.
   - `SourceAwareSemanticChunker` (`source-aware-v1`): structural chunking by paragraph (`#p=`), PDF page (`#page=`), ~45s audio/video windows (`#t=`), transcription segment (`#segment=`), terminology entry, translation unit, and verification claim.
4. **Embedding Provider Abstraction & Local Runtime** (`com.echoarchive.search.infrastructure.embedding`):
   - `EmbeddingProvider` + `EmbeddingProviderRegistry` enforcing single model/dimension compatibility per `IndexVersion`.
   - `LocalHttpEmbeddingProvider`: integrates local Ollama (`/api/embed`) or TEI (`/v1/embeddings`) with configurable timeouts, retry with backoff, batching, finite/non-zero vector checks, and L2 normalization.
   - `LocalFeatureHashEmbeddingProvider`: offline deterministic 384-d fallback when Ollama/TEI is disabled.
5. **Hybrid Search, RRF, Deduplication & Grouping** (`HybridSearchService`, `RrfRankingService`):
   - Default `HYBRID` mode fuses PostgreSQL FTS (`ts_rank_cd` + title trigram boost + `ts_headline`) and pgvector cosine distance (`1 - (embedding <=> query_vector)`) using Reciprocal Rank Fusion ($k = 60$), suppresses near-duplicate excerpts, and groups hits by parent archive record.
6. **Live Backend Authorization & Instant Revocation** (`SearchPermissionSqlHelper`, `SearchAuthorizationService`):
   - Enforces org membership, collection permissions, archive visibility/status, and live `search_source_policies` inside every SQL query and direct `/chunks/{chunkId}` & `/sources/{sourceType}/{sourceId}` fetch so permission revocation takes effect immediately.
   - Admin endpoints enforce `PLATFORM_ADMIN` or org roles holding `SEARCH_INDEX_ADMIN` / `SEARCH_POLICY_MANAGE`.
7. **Versioned Indexing & Kafka/Outbox Idempotency** (`IndexingJobOrchestrator`, `SearchIndexingEventConsumer`):
   - Safe `BUILDING -> VALIDATED -> ACTIVE` swaps (`uq_search_index_active`); never deletes the active index before validating replacement.
   - Idempotent `search_indexing_jobs` (`idempotency_key`), bounded retries, and `processed_messages` deduplication on topic `echoarchive.search.indexing.v1`.
8. **Web & Mobile Search Interfaces**:
   - Web (`apps/web/echoarchive-web/src/features/search/*`): global `/search`, mode/language/category/verified filters, safe `<mark>` highlighting (`HighlightedExcerpt`), PDF `#page=` / timestamp `#t=` navigation (`SourceViewerPage`), and `/search/admin` (`SearchAdminPage`).
   - Mobile (`apps/mobile/echoarchive-mobile/src/features/search/*`): search, mode/language chips, source detail view, and strict public-rights-only caching (`cachePolicy.ts`).

## 3. Database Migrations & Infrastructure

- `apps/backend/echoarchive-api/src/main/resources/db/migration/V20__create_search_index_tables.sql` (`vector`, `pg_trgm`, `search_index_versions`, `search_source_policies`, `knowledge_documents`, `knowledge_chunks`, `chunk_embeddings` + partial HNSW cosine indexes for 384/768/1024 dimensions)
- `V21__create_search_indexing_jobs_and_metrics.sql` (`search_indexing_jobs`, `search_query_audit_logs`, `search_quality_evaluations`)
- `V22__add_search_permissions.sql` (`SEARCH_INDEX_ADMIN`, `SEARCH_POLICY_MANAGE`, `SEARCH_EVALUATE`)
- `V23__ensure_multilingual_source_tables.sql`
- `infrastructure/database/Dockerfile` (`pgvector/pgvector:pg15` + `postgresql-15-postgis-3`) and `infrastructure/compose/docker-compose.yml` (`postgres` + optional `--profile ai` `ollama`).

## 4. Contracts & Documentation

- OpenAPI: [contracts/openapi/search-api.yaml](../../contracts/openapi/search-api.yaml)
- Event Schema: [contracts/events/search-indexing-events.json](../../contracts/events/search-indexing-events.json)
- Phase 09 Guides: [README.md](README.md), [database-erd.md](database-erd.md), [embedding-and-ranking.md](embedding-and-ranking.md), [security-and-permissions.md](security-and-permissions.md)

## 5. Verification & Test Outcomes (Observed Latest Runs)

- **Backend Phase 09 Suite** (`mvn test -Dtest=com.echoarchive.search.*Test` on Corretto 22.0.2):
  - **28 run, 0 failures, 0 errors, 1 skipped (`BUILD SUCCESS`)**
  - Passed: `EmbeddingProviderTest` (4/4), `IndexingEligibilityServiceTest` (4/4), `IndexingJobOrchestratorTest` (3/3), `RrfRankingServiceTest` (1/1), `SearchControllerSecurityTest` (6/6), `SearchQualityEvaluationTest` (1/1), `SourceAwareSemanticChunkerTest` (5/5), `UnicodeTextNormalizerTest` (3/3).
  - Skipped: `PgVectorSearchIntegrationTest` (1/1 skipped via `@EnabledIf("isDockerAvailable")` because Docker daemon was offline on the host).
- **Search Quality Evaluation Benchmark** (`SearchQualityEvaluationTest`, $k=3$, $n=6$ multilingual cultural heritage queries in `en`, `hi`, `hne`, `ta` with `feature-hash-local`):
  - `KEYWORD`: `P@3=0.333`, `R@3=1.000`, `MRR=1.000`, `NDCG@3=1.000`
  - `SEMANTIC`: `P@3=0.333`, `R@3=1.000`, `MRR=1.000`, `NDCG@3=1.000`
  - `HYBRID`: `P@3=0.333`, `R@3=1.000`, `MRR=1.000`, `NDCG@3=1.000`
- **Web Phase 09 (`apps/web/echoarchive-web`)**:
  - `tsc --noEmit` on `src/features/search/**/*` + `src/vite-env.d.ts`: **0 errors**.
  - `npx eslint src/features/search --ext ts,tsx --max-warnings 0`: **0 errors, 0 warnings**.
  - `node --test src/features/search/__tests__/searchFormatting.test.ts`: **3/3 passed**.
- **Mobile Phase 09 (`apps/mobile/echoarchive-mobile`)**:
  - `node --test src/features/search/__tests__/cachePolicy.test.ts`: **3/3 passed**.
  - `tsc --noEmit` on `src/features/search/**/*`: **0 errors in `src/features/search/**`** (1 pre-existing error in `src/features/authentication/services/authService.ts` due to missing `expo-random`).

## 6. Known Limitations & Environment Notes

1. `PgVectorSearchIntegrationTest` requires a running Docker daemon for Testcontainers `pgvector/pgvector:pg15`; while compiled and wired to `JdbcSearchQueryRepository` / `JdbcSearchIndexRepository`, live PostgreSQL SQL execution was not run in this environment because Docker Desktop was stopped.
2. Pre-existing Phase 03–04 modules in `apps/web/echoarchive-web` (`src/App.tsx`, `src/pages/*`, `vite.config.ts`) and `apps/mobile/echoarchive-mobile` (`authService.ts`), plus pre-existing `IdentityServiceTest` / `OrganizationServiceTest`, contain unrelated pre-Phase-09 issues that were preserved without altering prior test expectations.
3. Offline/test runs use `feature-hash-local` (deterministic bag-of-trigrams hashing); neural semantic recall requires starting the `--profile ai` `ollama` service with `nomic-embed-text`.
