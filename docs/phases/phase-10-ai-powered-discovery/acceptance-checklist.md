# Phase 10 Acceptance Checklist

- [x] Provider-independent `LlmProvider` + `MockLlmProvider` + `OllamaLlmProvider` (`/api/chat` structured JSON, timeout/retry/health)
- [x] Multilingual `QuestionUnderstandingProvider` (`en`, `hi`, `hne`, `ta`, `te`, `bn`, `ur`, comparison query splitting, follow-up continuity)
- [x] Phase 09 retrieval integration (`Phase09RagRetrievalAdapter` reusing `HybridSearchService` + historical-period filtering)
- [x] `EvidenceSelectionService` & `EvidenceSufficiencyService` (`SUFFICIENT`, `PARTIAL`, `INSUFFICIENT`, `CONFLICTING`, `RESTRICTED`)
- [x] `ContextAssembler` token budgets & XML `<EVIDENCE>` prompt-injection isolation + `SensitiveDataRedactor`
- [x] `CitationValidationService` rejecting invented citation IDs, record/chunk mismatches, revoked sources, and ungrounded claims
- [x] Flyway migrations V24 & V25 (no duplicate archive/user tables; hash-only evidence snapshots)
- [x] Conversation CRUD, multi-turn history, idempotent `/messages` & `/ask`, feedback, regeneration, RFC 9457 `ProblemDetail` errors
- [x] Security tests: cross-user isolation, cross-org blocking, revoked permission citation revalidation, prompt injection defense, rate limiting, no secrets in admin config
- [x] React Web AI Discovery UI + AI Governance admin dashboard + unit/lint/strict typecheck passing
- [x] React Native Mobile AI Home/Chat UI + live permission citation check + unit tests passing
- [x] OpenAPI specification (`contracts/openapi/ai-discovery-api.yaml`) & Phase 10 docs suite completed
- [ ] Live Docker Testcontainers PostgreSQL & interactive Ollama `qwen2.5:7b-instruct` end-to-end execution (pending Docker Desktop running on host)
