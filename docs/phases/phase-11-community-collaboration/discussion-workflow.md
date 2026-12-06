# Discussion & Threaded Comment Workflow (`DiscussionService`)

- Categories: `GENERAL_QUESTION`, `HISTORICAL_CONTEXT`, `TRANSLATION_HELP`, `SOURCE_REQUEST`, `METADATA_CORRECTION`, `CULTURAL_INTERPRETATION`, `RESEARCH_DISCUSSION`.
- Lifecycle: `OPEN` → `ANSWERED` → `RESOLVED` → `CLOSED` (with moderator moderation states `HIDDEN`/`REMOVED`).
- Threaded comments enforce configurable max depth (`community.max-thread-depth`, default 5), sanitize `<script>` payloads, enforce author-only edit/soft-delete, support follower tracking, and trigger mention/reply notifications.
