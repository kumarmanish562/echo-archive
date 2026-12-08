# Acceptance Checklist

- [x] Flyway migrations `V30` & `V31` (metric definitions, events, snapshots, aggregation jobs, report jobs & files, export audit, retention policies, `analytics.*` permissions)
- [x] Metric calculation formulas with zero-denominator `N/A`/`null` handling, dialect preservation, retry-safe media rates, and historical precision preservation
- [x] Privacy-minimized idempotent event ingestion & retention policies
- [x] Daily/monthly snapshot aggregation service + scheduler + retry support
- [x] Formula-safe CSV and PDF 1.4 report generation with SHA-256, expiry, re-checked download auth, and export audit trail
- [x] Tenant isolation & small-group suppression (`publicMinGroupSize = 5`) across organization, platform, and public endpoints
- [x] React Web organization & platform dashboards (`/analytics`, `/admin/analytics`) with accessible table views
- [x] React Native Mobile analytics screen (`AnalyticsOverview`) without offline private caching
- [x] OpenAPI specification (`contracts/openapi/analytics-api.yaml`) & event schema (`contracts/events/analytics-events.json`)
- [ ] Live Docker Testcontainers PostgreSQL run (pending Docker Desktop running on local host)
