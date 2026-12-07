# Testing Report (Observed Latest Results)

## Backend (`apps/backend/echoarchive-api`)
Command: `mvn -B clean test` (Corretto 22.0.2, Java 21 release bytecode target, 495 main files, 26 test files)
- **Total:** `77 run, 0 failures, 0 errors, 4 skipped (BUILD SUCCESS)`
- **Cultural Timeline & Geospatial Discovery (`com.echoarchive.discovery.*Test`):**
  - `CoordinateAndHistoricalDateTest`: `4/4 passed` (WGS84 validation, longitude-first WKT, antimeridian split, BCE/Saka/UNKNOWN date normalization, interval overlap)
  - `GeographicPrivacyAndGovernanceTest`: `3/3 passed` (`PUBLIC_EXACT`/`PUBLIC_APPROXIMATE`/`RESTRICTED`/`HIDDEN` viewer transformations, cluster count privacy, cache invalidation on policy update, cultural relationship evidence & `ORIGINATED_IN` governance)
  - `DiscoveryControllerSecurityTest`: `3/3 passed` (401 unauthenticated enforcement, GeoJSON viewport & RFC 9457 ProblemDetail invalid-bbox handling, timeline & cross-user saved-view 403 enforcement)
  - `PgPostGisDiscoveryIntegrationTest`: `1 skipped` (`@EnabledIf("isDockerAvailable")` — Docker Desktop offline on local host)
- **Full Regression (`Search`, `AI Discovery`, `Community`, `Identity`, `Organization`, `SecurityConfigTest`):** `63/63` executed tests passed (`3` additional Docker Testcontainers integration checks skipped while Docker Desktop is offline).

## Web (`apps/web/echoarchive-web`)
- `npx eslint src/features/discovery --ext ts,tsx --max-warnings 0`: **0 errors, 0 warnings**
- `npx tsc --noEmit` check on `src/features/discovery/**`: **0 errors**
- `node --test` across `src/features/*/__tests__/*.test.ts`: **13/13 passed** (`4/4` Discovery + `3/3` Community + `3/3` AI + `3/3` Search)

## Mobile (`apps/mobile/echoarchive-mobile`)
- `npx tsc --noEmit` check on `src/features/discovery/**`: **0 errors**
- `node --test` across `src/features/*/__tests__/*.test.ts`: **11/11 passed** (`3/3` Discovery + `2/2` Community + `3/3` AI + `3/3` Search)
