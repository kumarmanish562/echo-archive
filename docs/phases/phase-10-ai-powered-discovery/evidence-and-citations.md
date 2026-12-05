# Evidence Selection & Citation Validation

## Evidence Selection (`EvidenceSelectionService`)
- Drops non-publishable statuses (`DRAFT`, `SUBMITTED`, `IN_REVIEW`, `REJECTED`, `ARCHIVED`, `DELETED`, `SUPERSEDED`, `INVALIDATED`).
- Re-verifies permissions via `AiAuthorizationPort.isEvidencePermittedForAi`.
- Deduplicates near-identical chunks from the same record while preserving distinct source versions and conflicting records.
- Sorts `VERIFIED` provenance ahead of unverified material and enforces `max-evidence-items`.

## Citation Validation (`CitationValidationService`)
For every model-generated citation:
1. Confirms `evidenceId` exists in the request's `suppliedEvidence`.
2. Confirms `recordId` and `chunkId` match the exact retrieved `Evidence`.
3. Re-checks live source permission before accepting the citation.
4. Replaces any model-supplied anchor/URL with the trusted backend `SourceReference`.
5. Drops/flags ungrounded claims without valid `evidenceId` references and records `rejectedCitationCount`, `unsupportedClaimCount`, `citationPrecision`, `citationCoverage`, and `groundednessScore`.
