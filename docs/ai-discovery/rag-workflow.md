# RAG Pipeline Workflow (`RagOrchestrator`)

Every question follows a deterministic 12-step pipeline:
1. Validate non-empty text, max length (`echo.ai.max-question-length`), active user (`assertUserActive`), and supported language.
2. Check conversation ownership & organization AI permission (`hasAiPermissionForOrganization`).
3. Resolve `idempotency_key`: retries with a matching key return the already persisted assistant answer without duplicate rows or duplicate LLM calls.
4. Apply sliding-window per-user and per-organization rate limits (`InMemorySlidingWindowRateLimiter`).
5. Detect query language, intent (`CULTURAL_EXPLANATION`, `SUMMARY`, `COMPARISON`, `TIMELINE`, `SOURCE_DISCOVERY`), entities, and multi-turn history references via `QuestionUnderstandingProvider`.
6. Execute Phase 09 hybrid retrieval via `Phase09RagRetrievalAdapter` (with `historicalPeriodIds` support and restricted-match signal detection).
7. Filter, re-authorize, deduplicate, and rank top-`maxEvidenceItems` candidates in `EvidenceSelectionService`.
8. Classify sufficiency (`SUFFICIENT`, `PARTIAL`, `INSUFFICIENT`, `CONFLICTING`, `RESTRICTED`) in `EvidenceSufficiencyService`.
9. Build token-bounded prompt context with XML `<EVIDENCE>` sandboxing and `SensitiveDataRedactor` in `ContextAssembler`.
10. Generate structured JSON via active `LlmProvider` (`ollama` or `mock-local`), or return a safe deterministic abstention for `INSUFFICIENT`/`RESTRICTED`.
11. Validate all claims and citations in `CitationValidationService` (reject unknown IDs, mismatched versions, ungrounded claims, or revoked sources).
12. Persist messages, hash-only `ai_evidence_snapshots`, `ai_claims`, `ai_claim_evidence`, `ai_citations`, and `ai_generation_events`, recording Micrometer timers.
