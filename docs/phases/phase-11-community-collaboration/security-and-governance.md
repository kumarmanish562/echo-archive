# Security & Governance Controls

- Ownership enforced via JWT `@CurrentUser UUID` (`SecurityConfig` allowlist `/api/v1/community/**`, `/api/v1/admin/community/**`).
- Author-only edit/delete on comments, annotations, and drafts; decided contributions cannot be edited or withdrawn.
- Cross-organization isolation checked on discussions, annotations, review queues, and notifications.
- Self-approval disabled by default (`community.allow-self-approval=false`).
- Private reporter identity (`reporterId`) omitted from `ReportSummaryResponse`.
- RFC 9457 `ProblemDetail` error responses include `correlationId` cleanly without internal stack traces or private text leaks.
