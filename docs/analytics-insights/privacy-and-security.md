# Reporting, Privacy & Security Governance

- **CSV Export (`CsvAnalyticsReportGenerator`):** RFC 4180 quoting with formula-injection neutralization (`=`, `+`, `-`, `@`, `\t`, `\r` prefixed with `'`).
- **PDF Export (`PdfAnalyticsReportGenerator`):** Generates sanitized PDF 1.4 documents with SHA-256 checksums stored in `analytics_report_files` with automatic retention expiry (`ECHO_ANALYTICS_REPORT_RETENTION_DAYS=7`).
- **Authorization & Audit:** Permissions are verified on report creation AND re-verified on every `/reports/{id}/download` call; expired reports cannot be downloaded (`409 Conflict`). Every `CREATED`, `DOWNLOADED`, `EXPIRED`, and `DELETED` event is logged in `analytics_export_audit`.
- **Small-Group Suppression:** Public & geographic aggregates suppress positive counts below `ECHO_ANALYTICS_PUBLIC_MIN_GROUP_SIZE` (default `5`).
- **Cache Isolation:** Cache keys include organization ID, user ID, and filter parameters so cross-tenant data never leaks.
