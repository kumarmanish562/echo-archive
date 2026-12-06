# Testing Report (Observed Exact Results)

## Backend (Corretto 22.0.2, Java 21 bytecode target)
Command: `mvn test "-Dtest=com.echoarchive.ai.*Test,com.echoarchive.search.*Test"`
- **Total:** `45 run, 0 failures, 0 errors, 2 skipped (BUILD SUCCESS)`
- **AI Discovery Tests (16/16 executed passed, 1 skipped due to Docker offline):**
  - `AiControllerSecurityTest`: 6/6 passed
  - `CitationValidationAndSafetyTest`: 2/2 passed
  - `EvidenceSelectionAndSufficiencyTest`: 2/2 passed
  - `OllamaAndMockLlmProviderTest`: 2/2 passed
  - `RagOrchestratorAndGovernanceTest`: 3/3 passed
  - `RagEvaluationAndIntegrationTest`: 1/2 passed (`1 skipped` — Testcontainers PostgreSQL check skipped because Docker Desktop is not running on host)
- **Semantic Search Regression Suite (27/27 executed passed, 1 skipped due to Docker offline):**
  - `EmbeddingProviderTest` (4/4), `IndexingEligibilityServiceTest` (4/4), `IndexingJobOrchestratorTest` (3/3), `RrfRankingServiceTest` (1/1), `SearchControllerSecurityTest` (6/6), `SearchQualityEvaluationTest` (1/1), `SourceAwareSemanticChunkerTest` (5/5), `UnicodeTextNormalizerTest` (3/3), `PgVectorSearchIntegrationTest` (1 skipped — Docker offline)

## Web (`apps/web/echoarchive-web`)
- `npx tsc --noEmit` on `src/features/ai/**`, `src/features/search/**`, `src/vite-env.d.ts`: **0 errors** (pre-existing IAM/archive files such as `src/App.tsx` and `vite.config.ts` have unrelated pre-existing errors).
- `npx eslint src/features/ai src/features/search --ext ts,tsx --max-warnings 0`: **0 errors, 0 warnings**.
- `node --test src/features/ai/__tests__/citationUtils.test.ts src/features/search/__tests__/searchFormatting.test.ts`: **6/6 passed** (`3/3` AI + `3/3` Search).

## Mobile (`apps/mobile/echoarchive-mobile`)
- `npx tsc --noEmit` on `src/features/ai/**`: **0 errors in `src/features/ai/**`** (1 pre-existing missing `expo-random` import in `src/features/authentication/services/authService.ts`).
- `node --test src/features/ai/__tests__/aiMobilePolicy.test.ts src/features/search/__tests__/cachePolicy.test.ts`: **6/6 passed** (`3/3` AI + `3/3` Search).
