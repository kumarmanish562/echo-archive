# Version-Pinned Annotation Model (`AnnotationService`)

Supports target types: `RECORD_DESCRIPTION`, `PDF_PAGE`, `OCR_SEGMENT`, `TRANSCRIPTION_SEGMENT`, `TRANSLATION_SEGMENT`, `AUDIO_TIMESTAMP`, `VIDEO_TIMESTAMP`, `IMAGE_REGION`.

- Captures `source_version` at creation time and preserves full `edit_history` JSON snapshots on edits.
- Whenever the underlying `archive_records.version_number` advances beyond an open annotation's `source_version`, `markStaleAnnotationsForRecord` transitions that annotation to **`STALE`** rather than attaching old notes silently to revised text.
