# Geographic Privacy & Location Governance

`DefaultGeographicPrivacyService` executes on the backend for every map marker, cluster query, location lookup, and timeline location summary:
- Conservative default: new locations receive a `RESTRICTED` disclosure policy until reviewed and approved.
- `HIDDEN`: omitted from map geometry, coordinates, and cluster counts for all users.
- `RESTRICTED`: exact coordinates redacted for public/non-steward viewers; visible only to platform admins or organization stewards (`OWNER`, `ORG_ADMIN`, `ARCHIVE_MANAGER`).
- `ORGANIZATION_ONLY`: hidden from non-members; respects `generalizationLevel` for non-steward members.
- `PUBLIC_APPROXIMATE`: uses pre-approved `public_display_geometry` or deterministic grid-cell generalization sized by administrative level (`LOCALITY`, `DISTRICT`, `STATE`, `REGION`, `COUNTRY`) and omits locality names—never relying on random coordinate noise.
- `PUBLIC_EXACT`: disclosed only when `approvedAt != null` and unexpired (`expiresAt`).
- Cluster counts (`GET /api/v1/discovery/map/clusters`) and regional record counts are computed strictly from authorized, non-redacted locations, and updating a disclosure policy immediately invalidates `InMemoryDiscoveryCache`.
