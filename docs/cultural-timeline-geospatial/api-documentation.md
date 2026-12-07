# Cultural Timeline & Geospatial Discovery API

OpenAPI specification: [contracts/openapi/discovery-api.yaml](../../contracts/openapi/discovery-api.yaml).

- **Map & Locations:** `GET /api/v1/discovery/map`, `GET /api/v1/discovery/map/clusters`, `GET /api/v1/discovery/locations/{id}`, `POST /api/v1/discovery/locations`, `POST /api/v1/discovery/records/{recordId}/locations`, `PUT /api/v1/discovery/locations/{id}/policy`, `GET /api/v1/discovery/geographic-suggestions`
- **Regions:** `GET /api/v1/discovery/regions`, `GET /api/v1/discovery/regions/{id}`, `GET /api/v1/discovery/regions/{id}/records`
- **Timeline:** `GET /api/v1/discovery/timeline`, `GET /api/v1/discovery/timeline/{eventId}`, `GET /api/v1/discovery/timeline/periods`, `GET /api/v1/discovery/timeline/summary`, `GET /api/v1/discovery/timeline/records/{recordId}`, `POST /api/v1/discovery/timeline/records/{recordId}`
- **Cultural Relationships:** `GET /api/v1/discovery/records/{recordId}/relationships`, `GET /api/v1/discovery/relationships/{id}`, `POST /api/v1/discovery/relationships`, `POST /api/v1/discovery/relationships/{id}/review`
- **Combined & Saved Views:** `GET /api/v1/discovery/explore`, `POST /api/v1/discovery/saved-views`, `GET /api/v1/discovery/saved-views`, `PATCH /api/v1/discovery/saved-views/{id}`, `DELETE /api/v1/discovery/saved-views/{id}`

Web maps use a tile-independent GeoJSON vector canvas by default (with optional custom style URL support) to avoid production reliance on public demonstration tile servers, and provide an accessible list alternative. Mobile discovery runs on Expo ~50 without requesting device GPS permissions.
