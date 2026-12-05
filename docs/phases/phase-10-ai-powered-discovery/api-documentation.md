# API Documentation

OpenAPI 3.0.3 contract: [contracts/openapi/ai-discovery-api.yaml](../../../contracts/openapi/ai-discovery-api.yaml)

## Endpoints Summary
- **Conversations:** `POST /api/v1/ai/conversations`, `GET /api/v1/ai/conversations`, `GET /api/v1/ai/conversations/{id}`, `PATCH /api/v1/ai/conversations/{id}`, `DELETE /api/v1/ai/conversations/{id}`, `POST /api/v1/ai/conversations/ask`
- **Messages & Citations:** `POST /api/v1/ai/conversations/{id}/messages`, `GET /api/v1/ai/conversations/{id}/messages`, `GET /api/v1/ai/messages/{id}`, `GET /api/v1/ai/messages/{id}/citations`, `GET /api/v1/ai/citations/{id}/source`, `POST /api/v1/ai/messages/{id}/regenerate`
- **Feedback:** `POST /api/v1/ai/messages/{id}/feedback`
- **Admin & Ops:** `GET /api/v1/admin/ai/health`, `GET /api/v1/admin/ai/metrics`, `GET /api/v1/admin/ai/configuration`, `GET /api/v1/admin/ai/evaluations`, `POST /api/v1/admin/ai/evaluations`, `GET /api/v1/admin/ai/evaluations/{id}`

All errors conform to RFC 9457 `ProblemDetail` (`AiExceptionHandler`) with `correlationId` and redacted detail messages.
