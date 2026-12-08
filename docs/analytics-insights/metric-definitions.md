# Metric Definitions & Formulas

All rates return `null` (rendered as `N/A`) when their denominator is zero.

- **Archive Publication Rate:** `(Published Records / Eligible Active Non-Rejected Records) * 100`
- **Media Processing Success Rate:** `(Distinct Assets Completed or Approved / Distinct Terminal Completed + Failed Assets) * 100` (retries are tracked separately in `retriedJobs` without inflating denominators; human-reviewed `processing_results.status = 'APPROVED'` is reported separately from automated completion)
- **Approved Translation Coverage:** `(Records with Approved Translation / Total Transcriptions) * 100` — dialects (`dialects`) are tracked independently without merging into parent languages.
- **Contribution Approval Rate:** `(Approved Contributions / (Approved + Rejected)) * 100` (pending items excluded).
- **AI Citation Validity Rate:** `(Validated Authorized Citations / Citations Evaluated) * 100`
- **Geographic Coverage:** Uses privacy-filtered `geographic_disclosure_policies` (`RESTRICTED` / `HIDDEN` sites excluded from location breakdowns and counted only safely); low counts indicate documentation coverage rather than absence of heritage.
- **Historical Coverage:** Preserves `date_precision` (`EXACT`, `APPROXIMATE`, `RANGE`, `CENTURY`, `DECADE`, `UNKNOWN`) without converting uncertain dates to exact years.
