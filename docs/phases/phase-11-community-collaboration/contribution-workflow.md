# Knowledge Contribution Workflow

States: `DRAFT` → `SUBMITTED` → `UNDER_REVIEW` / `NEEDS_CLARIFICATION` → `APPROVED` / `REJECTED` / `WITHDRAWN` / `CONFLICTING`.

- Proposals support `Idempotency-Key` (`uq_knowledge_contributions_idem`) so client retries never duplicate submissions.
- Community contributors never write directly to `archive_records`; drafts and clarification updates stay isolated in `knowledge_contributions` + `community_contribution_history` until formally approved.
- Decided (`APPROVED`, `REJECTED`) proposals are locked against edits or withdrawal (`409 Conflict`).
