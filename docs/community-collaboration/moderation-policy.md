# Moderation Policy & Abuse Governance

- Report reasons: `SPAM`, `HARASSMENT`, `HATEFUL_CONTENT`, `MISINFORMATION_CONCERN`, `PRIVACY_VIOLATION`, `COPYRIGHT_CONCERN`, `CULTURAL_SENSITIVITY`, `OTHER`.
- `ReportSummaryResponse` deliberately omits `reporterId` so reporter privacy is protected.
- Moderation actions (`DISMISS_REPORT`, `HIDE_CONTENT`, `REMOVE_CONTENT`, `WARN_USER`, `TEMPORARILY_RESTRICT_USER`, `ESCALATE_TO_ADMIN`) require `community.moderation.review` / `community.moderation.action` and record an immutable audit trail in `community_moderation_actions` and `audit_logs`.
- Good-faith scholarly disagreement reported under `MISINFORMATION_CONCERN` cannot be silently removed without detailed policy rationale.
