# EchoArchive - Digital Cultural Heritage Platform

EchoArchive is a platform for preserving and discovering digital cultural heritage. Built with Spring Boot, React, and React Native.

## Platform Capabilities

### Product Requirements & Development Planning ✅
- Product requirements and user roles
- User workflows and acceptance criteria
- MVP scope definition

### System Architecture & Database Design ✅
- System architecture and technology stack
- Database schema and design
- API specifications

### Repository & Development Environment ✅
- Monorepo structure with Spring Boot, React, React Native
- Docker Compose infrastructure
- CI/CD pipelines

### Identity & Access Management ✅
- Keycloak integration and OIDC authentication
- Spring Security with JWT validation
- User profiles and organizations
- Role-based access control
- Collection-level permissions
- Audit logging

### Archive & Collection Management ✅
- Collection CRUD with archive/restore workflows
- Archive record CRUD with lifecycle management
- Taxonomy module (categories, languages, historical periods)
- Record versioning and revision history
- Search and filtering with pagination
- Collection statistics and access control

### Media Upload & Object Storage
- MinIO integration for local object storage
- Presigned uploads
- File validation
- SHA-256 checksums
- Media metadata
- Duplicate detection
- Download authorization

### Media Processing, Multilingual & Provenance Modules
- Transcription, translation, terminology, PDF/media processing, provenance & verification modules (`echoarchive-api`)

### Semantic Search, Knowledge Indexing & Intelligent Discovery ✅
- Multilingual knowledge extraction pipeline (`Archive`, `Transcription`, `Translation`, `Terminology`, `Verification`, `PDF`, `Media`)
- Pre-indexing cultural rights & AI eligibility enforcement (`IndexingEligibilityService`, `search_source_policies`)
- Versioned Unicode NFC normalization (`unicode-nfc-v1`) preserving Indic ZWNJ/ZWJ joiners
- Source-aware chunking (`source-aware-v1`: paragraphs, PDF pages, audio/video timestamps, segments, terminology entries, verification claims)
- Pluggable `EmbeddingProvider` (`local-http` for Ollama/TEI and `feature-hash-local` offline deterministic fallback)
- Hybrid retrieval combining PostgreSQL FTS (`tsvector` + `pg_trgm` + `ts_headline`) and `pgvector` cosine distance via Reciprocal Rank Fusion (`k=60`)
- Live query-time authorization and immediate permission revocation across search, chunk lookup, and admin endpoints
- Web (`apps/web/echoarchive-web`) and Mobile (`apps/mobile/echoarchive-mobile`) search & source navigation UIs
- See [Semantic Search Docs](docs/semantic-search/README.md) and [OpenAPI Search Contract](contracts/openapi/search-api.yaml)

### AI-Powered Cultural Discovery & RAG ✅
- Evidence-grounded conversational research assistant (`com.echoarchive.ai.*`) built directly atop Semantic Search retrieval
- Pluggable `LlmProvider` (`OllamaLlmProvider` local `/api/chat` JSON adapter + `MockLlmProvider` deterministic offline test adapter)
- Pre-generation `EvidenceSelectionService` & `EvidenceSufficiencyService` (`SUPPORTED`, `PARTIAL`, `INSUFFICIENT_EVIDENCE`, `CONFLICTING_SOURCES`, `RESTRICTED`)
- XML-delimited `<EVIDENCE>` prompt-injection isolation, `SensitiveDataRedactor`, per-user/org rate limits, idempotent message persistence, and strict `CitationValidationService`
- Live permission revalidation on citation source navigation (`GET /api/v1/ai/citations/{id}/source`) and RFC 9457 `ProblemDetail` errors
- Web (`/ai`, `/ai/admin`) and Mobile (`AiHome`, `AiChat`) conversational discovery & citation navigation UIs
- See [AI Discovery Docs](docs/ai-discovery/README.md) and [OpenAPI AI Discovery Contract](contracts/openapi/ai-discovery-api.yaml)

### Community Collaboration & Knowledge Contribution ✅
- Community profiles with visibility controls and transparent contribution recognition (`com.echoarchive.community.*`)
- Record/collection discussions, bounded threaded comments, mentions, followers, and lifecycle management
- Source-version-pinned annotations across descriptions, PDFs, OCR, audio/video timestamps, and automatic `STALE` detection
- Knowledge contribution proposal workflow (`DRAFT -> SUBMITTED -> APPROVED/REJECTED/NEEDS_CLARIFICATION`), reviewer queue, and `ArchiveRecordService` version creation preserving prior versions
- Content moderation reports (private reporter protection), audited moderation actions, transactional outbox notifications, Web (`/community/**`), and Mobile (`CommunityHome`, `DiscussionDetail`, `ContributionForm`) UIs
- See [Community Collaboration Docs](docs/community-collaboration/README.md) and [OpenAPI Community Contract](contracts/openapi/community-api.yaml)

### Cultural Timeline & Geospatial Discovery ✅
- PostGIS-enabled spatial locations, administrative & historical region hierarchy, alternate/historical place names (`V28`–`V29`)
- Backend `DefaultGeographicPrivacyService` (`PUBLIC_EXACT`, `PUBLIC_APPROXIMATE`, `ORGANIZATION_ONLY`, `RESTRICTED`, `HIDDEN`), cluster count protection, and immediate cache invalidation on policy updates
- BCE/calendar-aware `HistoricalDateService` preserving `DateType`, `DatePrecision` (`EXACT`, `APPROXIMATE`, `BEFORE`, `AFTER`, `RANGE`, `CENTURY`, `DECADE`, `UNKNOWN`), and interval filtering
- Evidence-backed cultural relationships (`CulturalRelationshipService`), Web (`/discovery`), and Expo Mobile (`DiscoveryExplorer`) views
- See [Cultural Timeline & Geospatial Docs](docs/cultural-timeline-geospatial/README.md) and [OpenAPI Discovery Contract](contracts/openapi/discovery-api.yaml)

### Analytics, Insights & Impact Measurement ✅
- Preservation, digitization/media, dialect-preserving language, PostGIS geographic, historical precision, community impact, AI/search quality, research engagement, platform operations, and public aggregate metrics (`V30`–`V31`)
- Privacy-minimized idempotent event ingestion, daily/monthly snapshot aggregation, small-group privacy suppression, and SHA-256 audited CSV (formula-safe) & PDF exports
- Web (`/analytics`, `/admin/analytics`) and Mobile (`AnalyticsOverview`) dashboards
- See [Analytics & Impact Docs](docs/analytics-insights/README.md), [OpenAPI Analytics Contract](contracts/openapi/analytics-api.yaml), and [Analytics Events Schema](contracts/events/analytics-events.json)

### Advanced AI Intelligence & Personalized Cultural Discovery ✅
- Evidence-grounded personalized and contextual cultural recommendations (`com.echoarchive.discoveryintelligence.*`, `V32`–`V33`)
- Modular candidate generation (Semantic, Keyword, Approved Relationships, Geographic, Dialect-Preserving Language, Historical Period & Category) with deterministic configurable multi-signal ranking (`WeightedRecommendationRanker`) and per-collection diversity capping
- Cycle-safe bounded knowledge graph traversal (`KnowledgeGraphTraversalService`, max depth 3, live permission checks at every hop, zero transitive origin inference)
- Human-in-the-loop cultural relationship governance (`RelationshipGovernanceService`), user-controlled personalization opt-in/out (`DiscoveryProfileService`), guided `ResearchPathwayService` with Markdown export, and quality evaluation (`Precision@K`, `Recall@K`, `MRR`, `nDCG@K`)
- Web (`/discover`, `/discover/pathways`, `/settings/discovery`, `/admin/relationships`) and Mobile (`DiscoverHome`, `ResearchPathway`) interfaces
- See [Advanced AI Discovery Docs](docs/advanced-ai-discovery/README.md), [OpenAPI Discovery Intelligence Contract](contracts/openapi/discovery-intelligence-api.yaml), and [Discovery Intelligence Events Schema](contracts/events/discovery-intelligence-events.json)

### Institutional Collaboration, Interoperability & External Integrations ✅
- Organization-scoped institutional workspaces, memberships, encrypted external repository credentials (`AES-256-GCM`), and SSRF-hardened outbound HTTP boundary (`SsrfProtectedHttpClient`) + XXE-safe XML parsing (`V34`–`V35`)
- Protocol adapters for **OAI-PMH 2.0** (resumption tokens, checkpoints, deleted record markers), **IIIF Presentation v2/v3** (non-destructive canvas/attribution viewing), and **REST/JSON-LD**
- Configurable metadata mapping preserving unmapped fields and date precision, duplicate detection, human-reviewed import to `DRAFT` records, and conflict-safe incremental synchronization protecting internal fields
- Expiring authorized exports (`DUBLIN_CORE_XML`, formula-safe `CSV`, `JSON`, `JSON_LD`), attributed `external_references`, scoped hashed API keys, Web (`/integrations/**`), and Mobile (`InteroperabilityHome`, `IiifViewer`) UIs
- See [Institutional Interoperability Docs](docs/institutional-interoperability/README.md), [OpenAPI Interoperability Contract](contracts/openapi/interoperability-api.yaml), and [Interoperability Events Schema](contracts/events/interoperability-events.json)

### Production Security, Performance, Reliability & Governance ✅
- Hardened `JwtDecoder` (asymmetric algorithm allowlist, required `sub`/`exp`/`iss`/`aud`/`nbf`), strict HTTP security headers (CSP, `X-Frame-Options: DENY`, HSTS, private `Cache-Control: no-store`), and trusted CORS origins (`SecurityConfig`)
- Category-scoped `RateLimitAndRequestValidationFilter` (RFC 9457 `429 Retry-After`, pagination ceilings, correlation ID MDC, Micrometer request/security metrics), `SensitiveLogRedactor`, and ZIP-bomb/path-traversal upload validation (`UploadSecurityValidator`)
- Centralized `ResourceAuthorizationService` decoupling visibility from media download, AI indexing, translation, precise location, and export rights + traceable `ConsentRecord` revocation & human-governed `CulturalRestrictionRequest` workflows (`V36`–`V38`)
- Personal `UserDataExport` & preservation-safe `DeletionRequest` lifecycle, composite hot-path DB indexes (`V37`), least-privilege RLS/role scripts & isolated backup restore verifier (`scripts/db/`), `k6` load script (`scripts/validation/k6-load-test.js`), Web (`/governance/privacy`), and Mobile (`PrivacyGovernance`) views
- See [Production Hardening Docs](docs/production-hardening/README.md), [Threat Model](docs/production-hardening/threat-model.md), [OpenAPI Governance Contract](contracts/openapi/governance-api.yaml), and [Governance Events Schema](contracts/events/governance-events.json)

## Local Development

### Prerequisites
- Java 21
- Node.js 18+
- Docker & Docker Compose
- PostgreSQL (or use Docker)

### Quick Start

1. **Start Infrastructure**
```bash
docker-compose -f infrastructure/compose/docker-compose.yml up -d
```

2. **Configure Keycloak**
- Access Keycloak at http://localhost:8081
- Default credentials: admin/admin
- Realm automatically imported from `infrastructure/keycloak/realm-export/echoarchive-realm.json`

3. **Start Backend**
```bash
cd apps/backend/echoarchive-api
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

4. **Start Web App**
```bash
cd apps/web/echoarchive-web
npm install
npm run dev
```

5. **Start Mobile App**
```bash
cd apps/mobile/echoarchive-mobile
npm install
npx expo start
```

## Project Structure

```
echo-archive/
├── apps/
│   ├── backend/echoarchive-api/      # Spring Boot backend
│   ├── web/echoarchive-web/          # React web application
│   └── mobile/echoarchive-mobile/    # React Native mobile app
├── infrastructure/
│   ├── compose/                      # Docker Compose configurations
│   └── keycloak/                     # Keycloak realm configuration
├── docs/                             # Documentation
└── scripts/                          # Development scripts
```

## Technology Stack

- **Backend:** Java 21, Spring Boot 3.2.1, Spring Security, Keycloak
- **Frontend:** React 18, TypeScript, Vite
- **Mobile:** React Native, Expo
- **Database:** PostgreSQL with PostGIS and pgvector (`pg_trgm`, HNSW cosine index)
- **AI/Search (Local):** Ollama / TEI HTTP embedding endpoint (optional `--profile ai`), deterministic `feature-hash-local` fallback
- **Infrastructure:** Docker, Docker Compose

## API Documentation

Once the backend is running, visit:
- Swagger UI: http://localhost:8080/swagger-ui.html
- API Docs: http://localhost:8080/v3/api-docs

## Authentication

EchoArchive uses Keycloak for authentication with OpenID Connect (OIDC).

### Keycloak Configuration
- Realm: `echoarchive`
- Clients: `echoarchive-web`, `echoarchive-mobile`, `echoarchive-api`
- URLs: http://localhost:8081/realms/echoarchive

## Contributing

Branch flow: `feature/*` → `dev` → `main` (default) → `prod`.

1. Create a feature branch from `dev` (or `main`)
2. Make your changes
3. Run tests
4. Submit a pull request to `dev` or `main`

## License

MIT License