# Contribution Review & Archive Version Integration

- **Reviewer Authorization:** Requires `community.contribution.review` inside the contribution's `organization_id`. Cross-organization reviewers are blocked (`403`).
- **Self-Approval Restriction:** When `community.allow-self-approval=false` (default), contributors cannot approve or review their own contributions.
- **On `APPROVE`:** `ContributionAndReviewService` delegates cleanly to `ArchiveIntegrationPort` (`ArchiveRecordService.applyApprovedCommunityContribution`), saving an immutable baseline snapshot (if missing), incrementing `archive_records.version_number`, storing the new version in `archive_record_versions`, flagging outdated annotations `STALE`, logging audit/outbox history, awarding transparent recognition events, and notifying the contributor.
