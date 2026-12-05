# Evaluation Strategy (`RagEvaluationService`)

Benchmarked via `RagEvaluationService` against a reproducible 5-case multilingual cultural discovery dataset covering:
1. Supported festival/practice explanation (`SUPPORTED`)
2. Oral history transcript summary with timestamp citations (`SUPPORTED`)
3. Conflicting archival vs oral accounts (`CONFLICTING_SOURCES`)
4. Unsupported factual question abstention (`INSUFFICIENT_EVIDENCE`)
5. Restricted cultural policy access denial (`RESTRICTED` / zero leakage)

## Observed Baseline (`mock-local`, `RagEvaluationAndIntegrationTest`)
- **Groundedness Score:** `1.000`
- **Citation Precision:** `1.000`
- **Citation Coverage:** `1.000`
- **Abstention Accuracy:** `1.000`
- **Permission Leakage Count:** `0`
- **Average Pipeline Latency:** `9.8 ms`
