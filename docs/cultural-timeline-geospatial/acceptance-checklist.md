# Acceptance Checklist

- [x] PostGIS extension enabled & Flyway migrations `V28`–`V29` with GiST spatial indexes and separate `public_display_geometry`
- [x] WGS84 coordinate validation (longitude-first), bounding-box & antimeridian split, historical/alternate place names
- [x] `DefaultGeographicPrivacyService` (`PUBLIC_EXACT`, `PUBLIC_APPROXIMATE`, `ORGANIZATION_ONLY`, `RESTRICTED`, `HIDDEN`) + cluster privacy + cache invalidation
- [x] `HistoricalDateService` (`DateType`, `DatePrecision`, negative BCE chronology, calendar systems, interval intersection, unknown-date safety)
- [x] Evidence-backed `CulturalRelationshipService` (mandatory evidence, no ungrounded `ORIGINATED_IN` approval, no self-approval)
- [x] REST controllers, RFC 9457 errors, `SecurityConfig` routes, and OpenAPI contract (`contracts/openapi/discovery-api.yaml`)
- [x] Web interactive GeoJSON map, timeline tabs, combined explorer, saved views, accessible list view, and unit tests
- [x] Mobile Expo-compatible map/timeline/list explorer (no GPS permission) and policy unit tests
- [ ] Live Docker Testcontainers PostGIS SQL run (pending Docker Desktop running locally)
