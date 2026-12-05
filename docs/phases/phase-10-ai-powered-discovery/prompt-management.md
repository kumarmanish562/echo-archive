# Prompt Management & Versioning

All prompt templates are version-controlled classpath artifacts under `apps/backend/echoarchive-api/src/main/resources/ai/prompts/`:
- `answer-generation-v1.txt`
- `question-understanding-v1.txt`
- `evidence-sufficiency-v1.txt`
- `answer-translation-v1.txt`
- `claim-grounding-v1.txt`

`PromptTemplateRegistry` validates prompt version names (`[a-z0-9-]+`), renders `{{responseLanguage}}`, and caches templates safely. Every persisted assistant message (`ai_messages.prompt_version`) and telemetry row (`ai_generation_events.prompt_version`) records the exact prompt version used. Raw system prompts are never exposed through API responses.
