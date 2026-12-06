# Acceptance Checklist

- [x] Community profiles with customizable visibility & transparent recognition (no PII leaked)
- [x] Record & collection discussions, threaded comments, mentions, followers, resolve/close
- [x] Version-pinned archive annotations & automatic `STALE` transition when underlying record advances
- [x] Knowledge contribution lifecycle (`DRAFT -> SUBMITTED -> UNDER_REVIEW / NEEDS_CLARIFICATION -> APPROVED / REJECTED / WITHDRAWN`) with idempotency
- [x] Reviewer authorization, cross-org blocking, self-approval prevention & archive version creation via `ArchiveRecordService`
- [x] Content moderation reports (reporter privacy protected), audited moderation actions & scholarly-disagreement safeguards
- [x] In-app notifications respecting preferences + transactional `outbox_events` & `audit_logs`
- [x] Web (`/community`, `/community/discussions`, `/community/contributions`, `/community/profile`) & Mobile (`CommunityHome`, `DiscussionDetail`, `ContributionForm`) interfaces
- [x] Backend security/E2E/regression tests (54 run, 0 failed, 3 Docker-offline skipped), Web tests (9/9), Mobile tests (8/8) passing
- [x] OpenAPI specification (`contracts/openapi/community-api.yaml`), outbox schema (`contracts/events/community-events.json`), and Community Collaboration docs completed
- [ ] Live Docker Testcontainers Flyway execution against PostgreSQL (pending Docker Desktop running on host)
