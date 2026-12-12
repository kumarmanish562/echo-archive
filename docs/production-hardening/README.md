# Production Security, Performance, Reliability & Governance

## Overview
This operational baseline hardens EchoArchive (`echoarchive-api`, PostgreSQL/PostGIS/`pgvector`, Redis, Kafka, MinIO, React Web, and Expo Mobile) for multi-tenant institutional preservation under local-first verification.

## Implemented Controls

### 1. Authentication, HTTP Security Headers & CORS (`SecurityConfig`, `JwtDecoder`)
- Enforces `RS256/RS384/RS512/ES*/PS256` asymmetric algorithms (explicitly blocking `alg=none`), required `sub` and `exp`, configurable `iss`/`aud` via `KeycloakProperties`, and `nbf` verification.
- Strict security headers enabled:
  - `Content-Security-Policy: default-src 'self'; frame-ancestors 'none'; object-src 'none'; base-uri 'self'`
  - `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: strict-origin-when-cross-origin`, `Permissions-Policy`, HSTS, and `Cache-Control: no-store, no-cache, must-revalidate, private` on private API endpoints.

### 2. Rate Limiting, Request Validation & Upload Hardening (`RateLimitAndRequestValidationFilter`, `UploadSecurityValidator`)
- Category-scoped rate limits (`AUTH`, `EXPORT`, `AI`, `UPLOAD`, `SEARCH`, `WRITE`, `READ`) returning RFC 9457 `429 Too Many Requests` with `Retry-After` and `X-RateLimit-Remaining`.
- Enforces pagination ceilings (`maxPageSize = 100`), path-traversal blocking (`..`, null bytes), MIME allowlisting, baseline executable blocking via `MalwareScannerPort`, and ZIP-bomb/Zip-Slip protection (`maxZipEntries`, `maxZipUncompressedBytes`, `maxZipCompressionRatio`).

### 3. Centralized Resource Authorization & Cultural Privacy (`ResourceAuthorizationService`, `CulturalGovernanceService`)
- `LiveResourceAuthorizationService` decouples `record.visibility` from `MEDIA_VIEW`, `MEDIA_DOWNLOAD`, `MEDIA_REPRODUCE`, `CONTENT_TRANSLATE`, `CONTENT_AI_INDEX`, `CONTENT_AI_PROCESS`, `LOCATION_PRECISE_DISCLOSURE`, `CONTENT_EXPORT`, and `CONTENT_COMMERCIAL_USE`.
- `ConsentRecord` tracking ensures revoked or expired consent immediately blocks AI indexing, export, media download, and commercial reuse.
- `CulturalRestrictionRequest` routes community concerns to human review (never AI auto-decisions) and synchronously updates `cultural_rights_policies` and `search_source_policies` + invalidates discovery caches.

### 4. Data Classification & Preservation-Safe Lifecycle (`DataLifecycleService`)
- Seeds `data_classification_policies` across `PUBLIC`, `INTERNAL`, `RESTRICTED`, `SENSITIVE`, and `SECRET`.
- Personal data exports (`POST /api/v1/governance/privacy/exports`) are owner-locked (IDOR checked) and time-bounded (7 days).
- Deletion requests (`POST /api/v1/governance/privacy/deletions`) support `REVIEW_REQUIRED -> ANONYMIZED / RETAINED / PURGED`, anonymizing user profile details and preferences while preserving institutionally owned published archive records.

### 5. Database Least-Privilege, Indexes, Backups & Worker Recovery
- Migrations: `V36__create_governance_security_and_lifecycle_tables.sql`, `V37__add_performance_indexes.sql`, `V38__add_governance_permissions.sql`.
- Least-privilege DB roles + transaction-scoped RLS policy starter: [db-roles-and-rls.sql](../../scripts/db/db-roles-and-rls.sql).
- Isolated backup & restore verification script: [db-backup-verify.ps1](../../scripts/db/db-backup-verify.ps1) (logs RPO/RTO checks to `backup_verification_runs`).
- Load validation script: [k6-load-test.js](../../scripts/validation/k6-load-test.js).
- `WorkerReliabilityAndBackupService` classifies transient vs `PERMANENT_VALIDATION` errors (routing permanent validation failures directly to `job_dead_letters` without retry storms) and sweeps expired `worker_heartbeats` leases.
- `SensitiveLogRedactor` redacts bearer tokens, passwords, and secrets from structured JSON logs while Micrometer records request latency & security denials.

## Incident Response Runbook
1. **Suspected Cross-Tenant or Cultural Data Leak**: Immediately revoke offending user session/tokens in Keycloak (`status = DEACTIVATED`), submit or approve `CulturalRestrictionRequest` (`SACRED_RESTRICTED`), verify `search_source_policies.public_search_allowed = FALSE` & cache invalidation, and inspect `audit_logs` + `integration_audit_logs`.
2. **Stuck Background Workers / Queue Backlog**: Inspect `/api/v1/governance/reliability/workers` (`STALLED` leases) and `/api/v1/governance/reliability/dead-letters`, resolve transient downstream outage (Kafka/MinIO/PostgreSQL), and resolve dead letters after verifying idempotency.
3. **Database Recovery**: Execute isolated restore test via `scripts/db/db-backup-verify.ps1` before promoting verified dump to primary, checking `record_count_verified` and checksums against RPO (`15m`) / RTO (`4h`) targets.

## Remaining Items Requiring Pre-Production External Verification
- External enterprise penetration test & formal legal/compliance sign-off prior to public launch.
- Managed KMS / HashiCorp Vault wiring & TLS ingress termination in deployment infrastructure.
- Execution of `k6` and live Docker restore drills against full-scale staging datasets.
