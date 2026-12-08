# Testing Report (Observed Exact Results)

## Backend (`apps/backend/echoarchive-api`)
Command: `mvn -B clean test` (Corretto 22.0.2, Java 21 release target, 524 main files, 30 test files)
- **Total:** `87 run, 0 failures, 0 errors, 5 skipped (BUILD SUCCESS)`
- **Analytics & Impact Suite (`com.echoarchive.analytics.*Test`):**
  - `AnalyticsControllerSecurityTest`: `3/3 passed` (401 unauthenticated enforcement, cross-tenant 403 `ProblemDetail`, suppressed public overview, checksummed CSV export download, non-admin aggregation 403)
  - `MetricCalculationAndEventTest`: `3/3 passed` (zero-denominator `null` handling, small-group suppression, bounded date range & timezone validation, private field stripping & idempotent duplicate event detection)
  - `ReportGenerationAndSecurityTest`: `3/3 passed` (CSV formula-injection neutralization, valid `%PDF-1.4` header/EOF generation, cross-organization download block, expired report rejection, tenant-scoped cache isolation)
  - `PgAnalyticsIntegrationTest`: `1 skipped` (`@EnabledIf("isDockerAvailable")` — Docker Desktop offline on local host)
- **Full Repository Regression (`Discovery`, `Community`, `AI`, `Search`, `Identity`, `Organization`, `SecurityConfigTest`):** `73/73` executed tests passed (`4` Docker Testcontainers PostgreSQL/PostGIS/pgvector integration cases skipped while Docker Desktop is stopped).

## Web (`apps/web/echoarchive-web`)
- `npx eslint src/features/analytics --ext ts,tsx --max-warnings 0`: **0 errors, 0 warnings**
- `npx tsc --noEmit` on `src/features/analytics/**`: **0 errors**
- `node --test` across `src/features/*/__tests__/*.test.ts`: **16/16 passed** (`3/3` Analytics + `4/4` Discovery + `3/3` Community + `3/3` AI + `3/3` Search)

## Mobile (`apps/mobile/echoarchive-mobile`)
- `npx tsc --noEmit` on `src/features/analytics/**`: **0 errors**
- `node --test` across `src/features/*/__tests__/*.test.ts`: **13/13 passed** (`2/2` Analytics + `3/3` Discovery + `2/2` Community + `3/3` AI + `3/3` Search)
