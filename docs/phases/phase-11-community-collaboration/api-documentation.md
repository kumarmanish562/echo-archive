# Phase 11 API Documentation

OpenAPI 3.0.3 contract: [contracts/openapi/community-api.yaml](../../../contracts/openapi/community-api.yaml).

- Profiles: `GET/PATCH /api/v1/community/profiles/me`, `GET /api/v1/community/profiles/{userId}`
- Discussions & Comments: `POST/GET /api/v1/community/discussions`, `GET/PATCH /api/v1/community/discussions/{id}`, `POST/GET /api/v1/community/discussions/{id}/comments`, `PATCH/DELETE /api/v1/community/comments/{id}`, `POST/DELETE /api/v1/community/discussions/{id}/follow`, `POST /api/v1/community/discussions/{id}/resolve`
- Annotations: `POST /api/v1/community/annotations`, `GET /api/v1/community/records/{recordId}/annotations`, `GET/PATCH /api/v1/community/annotations/{id}`, `POST /api/v1/community/annotations/{id}/resolve`
- Contributions & Reviews: `POST/GET /api/v1/community/contributions`, `GET/PATCH /api/v1/community/contributions/{id}`, `/submit`, `/withdraw`, `/history`, `GET /api/v1/community/reviews/queue`, `POST/GET /api/v1/community/contributions/{id}/review(s)`
- Moderation & Notifications: `POST /api/v1/community/reports`, `GET /api/v1/admin/community/reports`, `POST /api/v1/admin/community/reports/{id}/actions`, `GET /api/v1/community/notifications`, `PATCH /{id}/read`, `PATCH /read-all`, `GET/PATCH /preferences`
