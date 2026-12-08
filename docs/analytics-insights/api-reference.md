# API Reference

OpenAPI specification: [contracts/openapi/analytics-api.yaml](../../contracts/openapi/analytics-api.yaml).
- Organization endpoints: `GET /api/v1/analytics/organization/{overview,archive,media,geography,languages,history,community,discovery,research}` and `GET /api/v1/analytics/contributors/me`
- Platform & aggregation endpoints: `GET /api/v1/analytics/platform/overview`, `POST /api/v1/analytics/admin/aggregations/run`, `GET /api/v1/analytics/admin/aggregations`, `GET /api/v1/analytics/admin/aggregations/{jobId}`, `POST /api/v1/analytics/admin/aggregations/{jobId}/retry`
- Public aggregate endpoints: `GET /api/v1/analytics/public/{overview,geography,languages,history}`
- Report endpoints: `POST /api/v1/analytics/reports`, `GET /api/v1/analytics/reports`, `GET /api/v1/analytics/reports/{reportId}`, `GET /api/v1/analytics/reports/{reportId}/download`, `DELETE /api/v1/analytics/reports/{reportId}`, `GET /api/v1/analytics/reports/templates`
- Events & definitions: `POST /api/v1/analytics/events`, `GET /api/v1/analytics/metrics`
