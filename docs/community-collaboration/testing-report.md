# Testing Report (Observed Exact Results)

## Backend (`mvn test "-Dtest=com.echoarchive.community.*Test,com.echoarchive.ai.*Test,com.echoarchive.search.*Test"` on Corretto 22.0.2)
- **Total:** `54 run, 0 failures, 0 errors, 3 skipped (BUILD SUCCESS)`
- **Community Collaboration Tests (`8/8` executed passed, `1` skipped due to Docker offline):**
  - `CommunityControllerSecurityTest` (4/4 passed)
  - `ContributionWorkflowAndE2ETest` (2/2 passed — end-to-end contribution/clarification/approval/archive-versioning/stale-annotation/audit/idempotency + moderation security)
  - `DiscussionAndAnnotationTest` (2/2 passed — comment ownership, mention notifications, private org isolation, stale annotation detection)
  - `PgCommunityIntegrationTest` (1 skipped via `@EnabledIf("isDockerAvailable")` while Docker Desktop is stopped)
- **AI Discovery & Semantic Search Regression:** `16/16` AI Discovery + `27/27` Semantic Search executed tests passed; 2 Docker Testcontainers tests skipped cleanly while Docker Desktop is stopped.

## Web (`apps/web/echoarchive-web`)
- `npx tsc --noEmit --strict --noUnusedLocals --noUnusedParameters` across `src/features/community/**`, `ai/**`, `search/**`: **0 errors**.
- `npx eslint src/features/community src/features/ai src/features/search --ext ts,tsx --max-warnings 0`: **0 errors, 0 warnings**.
- `node --test`: **9/9 passed** (`3/3` Community + `3/3` AI + `3/3` Search).

## Mobile (`apps/mobile/echoarchive-mobile`)
- `npx tsc --noEmit` across `src/features/community/**`: **0 errors in `src/features/community/**`** (pre-existing `expo-random` import error remains only in `src/features/authentication/services/authService.ts`).
- `node --test`: **8/8 passed** (`2/2` Community + `3/3` AI + `3/3` Search).
