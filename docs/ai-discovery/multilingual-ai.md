# Multilingual AI Capabilities

Supported languages (`echo.ai.supported-languages`): `en`, `hi`, `hne` (Chhattisgarhi), `mr`, `sa`, `ta`, `te`, `bn`, `ur`.

- `HeuristicQuestionUnderstandingProvider` detects script ranges (Devanagari including Chhattisgarhi hints, Tamil, Telugu, Bengali, Urdu, Latin) and preserves the raw query wording.
- Users may ask in one language and request an explicit `responseLanguage` supported by the backend.
- Phase 09 evidence metadata records whether a source chunk originates from a `TRANSLATION` (`translatedSource = true`) and preserves original-language titles and anchors.
- When an answer incorporates translated material or differs from the query language, `translatedAnswer = true` is persisted and surfaced as an explicit AI-translation notice in both Web and Mobile UIs; AI outputs never overwrite approved archive translations.
