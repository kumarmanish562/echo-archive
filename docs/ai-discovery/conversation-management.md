# Conversation Management & Follow-Up Questions

Conversations (`ai_conversations`) are strictly user-owned (`user_id`) and soft-deleted (`status = 'DELETED'`).

- **CRUD:** Create, filter/list paginated history, rename, and delete conversations via `AiConversationController`.
- **Follow-ups:** `RagOrchestrator` passes a bounded recent history window (`conversation-history-limit`) for topic continuity while issuing fresh permission-filtered hybrid search retrieval queries for every new question—never treating prior assistant messages as archival evidence.
- **Idempotency:** `ai_messages` enforces a unique partial index `(conversation_id, idempotency_key)` on `USER` turns; client retries return the already persisted `AiAnswer` without creating duplicate messages or invoking the LLM again.
- **Feedback & Regeneration:** Users can submit `HELPFUL`, `PARTIAL`, or `NOT_HELPFUL` feedback (`ai_feedback`) or regenerate any linked assistant response.
