# LLM Provider Integration

`LlmProvider` (`com.echoarchive.ai.domain.port.LlmProvider`) defines:
- `LlmResponse generate(LlmRequest request)`
- `LlmProviderMetadata metadata()` (exposes `providerId`, `modelName`, `supportsStructuredJson`, `supportsStreaming`, `localOnly`, `maxContextTokens`, `supportedLanguages`)
- `boolean isHealthy()`

## Implementations
- **`OllamaLlmProvider` (`provider = "ollama"`):** Calls local `POST /api/chat` with `format: "json"`, configured `ECHO_AI_MODEL` (default `qwen2.5:7b-instruct`), request timeout (`ECHO_AI_REQUEST_TIMEOUT_MS`), and bounded retries (`ECHO_AI_MAX_RETRIES`). Health checks call `/api/tags`. Maps timeouts to `PROVIDER_TIMEOUT` (HTTP 504) and connection failures to `PROVIDER_UNAVAILABLE` (HTTP 503).
- **`MockLlmProvider` (`provider = "mock-local"`):** Deterministic provider for offline development and automated test suites (`application-test.yml`). Produces structured claims/citations referencing only supplied `evidenceItems`, handles abstentions and conflicting accounts, and neutralizes prompt-injection markers.

`LlmProviderRegistry` strictly uses the configured active provider and never silently switches to an external provider.
