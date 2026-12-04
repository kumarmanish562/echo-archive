# Phase 09 Embedding Models, Chunking & Hybrid RRF Ranking

## Text Normalization (`UnicodeTextNormalizer`, `unicode-nfc-v1`)

1. Normalizes Unicode to `NFC` while preserving Indic/Arabic joiners (`U+200C` ZWNJ, `U+200D` ZWJ).
2. Removes invisible noise (`BOM`, soft hyphen, zero-width space) and control characters.
3. Unifies typographic quotes/dashes and collapses redundant whitespace.
4. Original source excerpts are preserved verbatim in `knowledge_chunks.original_excerpt` for display and `ts_headline` highlighting.

## Source-Aware Chunking (`SourceAwareSemanticChunker`, `source-aware-v1`)

- `ARCHIVE_DESCRIPTION` -> `PARAGRAPH` chunks (`#p={paragraphIndex}`)
- `PDF_DOCUMENT` -> `PDF_PAGE` chunks (`#page={pageNumber}`)
- `MEDIA_TRANSCRIPT` -> `AUDIO_VIDEO_WINDOW` ~45s windows (`#t={seconds}`)
- `TRANSCRIPTION_SEGMENT` -> `TRANSCRIPTION_SEGMENT` preserving `segmentId`, `speakerLabel`, `startTimeMs`, `endTimeMs`
- `TERMINOLOGY_ENTRY` -> cohesive `TERMINOLOGY_ENTRY` preserving `termId`
- `VERIFICATION_ASSESSMENT` -> `VERIFICATION_CLAIM` preserving `claimId` and decision rationale
- `TRANSLATION` -> `TRANSLATION_UNIT`

## Embedding Provider Architecture

- **`EmbeddingProvider`** defines `providerId`, `modelName`, `modelVersion`, `dimension`, `supportedLanguages`, `embed`, and `embedBatch`.
- **`LocalHttpEmbeddingProvider`** integrates with Ollama (`/api/embed`) or TEI/OpenAI (`/v1/embeddings`), enforcing timeouts, exponential backoff retries, batching, language support validation, non-zero/finite vector checks, and L2 normalization.
- **`EmbeddingProviderRegistry`** verifies that the runtime provider matches `search_index_versions` (`provider`, `model`, `modelVersion`, `dimension`) before indexing or semantic querying.

## Hybrid Retrieval & Reciprocal Rank Fusion (`RrfRankingService`)

- Default mode is **`HYBRID`**.
- Candidate pools are fetched from PostgreSQL FTS (`ts_rank_cd` + title boost + `pg_trgm` `similarity`) and `pgvector` cosine similarity (`1 - (embedding <=> query_vector)`).
- Scores are fused via Reciprocal Rank Fusion:

$$\text{RRF}(d) = \sum_{m \in \{\text{keyword}, \text{semantic}\}} \frac{1}{k + \text{rank}_m(d)}, \quad k = 60$$

- Near-duplicate excerpts within the same `archiveRecordId` are suppressed, and remaining hits are grouped by parent record with top-3 matched chunks.
