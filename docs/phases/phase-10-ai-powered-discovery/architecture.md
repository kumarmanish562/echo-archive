# Phase 10 Architecture

Phase 10 preserves the EchoArchive modular monolith under `com.echoarchive.ai`, strictly separating:
- `api`: REST controllers (`AiConversationController`, `AiMessageController`, `AiFeedbackController`, `AiAdminController`), RFC 9457 `AiExceptionHandler`, and DTOs.
- `domain/model` & `domain/port`: pure Java 21 domain types and ports (`LlmProvider`, `QuestionUnderstandingProvider`, `RagRetrievalPort`, `AiAuthorizationPort`, `AiRepository`, `AiRateLimiter`).
- `domain/service`: `RagOrchestrator`, `EvidenceSelectionService`, `EvidenceSufficiencyService`, `ContextAssembler`, `CitationValidationService`, `PromptTemplateRegistry`, `AiConversationService`.
- `infrastructure`: `OllamaLlmProvider`, `MockLlmProvider`, `HeuristicQuestionUnderstandingProvider`, `Phase09RagRetrievalAdapter`, `LiveAiAuthorizationAdapter`, `JdbcAiRepository`, `InMemorySlidingWindowRateLimiter`, `RagEvaluationService`.

```mermaid
sequenceDiagram
    participant Client as Web / Mobile Client
    participant API as AiConversationController
    participant Orch as RagOrchestrator
    participant P09 as Phase09RagRetrievalAdapter
    participant Suf as EvidenceSelection & Sufficiency
    participant LLM as Ollama / Mock LlmProvider
    participant Val as CitationValidationService
    participant DB as PostgreSQL (V24)

    Client->>API: POST /api/v1/ai/conversations/ask
    API->>Orch: askQuestion(question, userId, idempotencyKey)
    Orch->>DB: Check conversation ownership & idempotency
    Orch->>P09: retrieve(queries, filter, userId)
    P09-->>Orch: Permission-filtered SearchHits + restrictedSignal
    Orch->>Suf: select + assess sufficiency
    alt INSUFFICIENT or RESTRICTED
        Orch-->>API: Deterministic Abstention (0 invented citations)
    else SUFFICIENT / PARTIAL / CONFLICTING
        Orch->>LLM: generate(structured JSON + XML-delimited <EVIDENCE>)
        LLM-->>Orch: LlmResponse (claims + citations)
        Orch->>Val: Validate IDs, versions, live permissions & claim grounding
        Val-->>Orch: Validated AnswerAssessment
    end
    Orch->>DB: Persist message, snapshots (hash only), claims, citations, telemetry
    Orch-->>Client: AiAnswerResponse
```
