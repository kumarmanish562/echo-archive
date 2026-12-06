# Security & Cultural Governance

1. **Tenant & User Ownership:** Authenticated JWT subject (`@CurrentUser UUID`) owns `ai_conversations`; cross-user access returns `404` / `403`. Client-supplied org/permission fields are ignored in favor of DB memberships.
2. **Pre-Retrieval & Selection Re-Validation:** `Phase09RagRetrievalAdapter` and `LiveAiAuthorizationAdapter` check `SearchPermissionSqlHelper` + `search_source_policies` (`ai_indexing_allowed`, `SACRED_RESTRICTED`, `CONFIDENTIAL`, and optional strict public opt-in via `ECHO_AI_REQUIRE_PUBLIC_AI_OPT_IN`).
3. **Citation Revocation Re-Check:** `GET /api/v1/ai/citations/{id}/source` and `/messages/{id}/citations` re-verify live source permissions before resolving chunks.
4. **Prompt Injection Defense:** `ContextAssembler` and `SensitiveDataRedactor` delimit untrusted OCR/transcript excerpts in `<EVIDENCE>` blocks, sanitize XML breakout tags (`</EVIDENCE>`, `<SYSTEM>`), and redact emails/tokens/API keys/precise coordinates from logs and prompts.
5. **Rate Limiting & Safe Admin Telemetry:** `InMemorySlidingWindowRateLimiter` returns HTTP `429` (`ProblemDetail`); `/api/v1/admin/ai/configuration` never returns system prompts or credentials.
