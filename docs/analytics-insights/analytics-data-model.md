# Data Model (`V30`–`V31`)

- `V30__create_analytics_tables.sql`: creates `dialects` (if missing) + `analytics_metric_definitions`, `analytics_events`, `analytics_snapshots`, `analytics_aggregation_jobs`, `analytics_report_jobs`, `analytics_report_files`, `analytics_user_preferences`, `analytics_export_audit`, `analytics_feedback_metrics`, and `analytics_retention_policies`.
- `V31__add_analytics_permissions.sql`: adds `analytics.platform.read`, `analytics.organization.read`, `analytics.collection.read`, `analytics.community.read`, `analytics.discovery.read`, `analytics.research.read`, `analytics.export`, `analytics.public.read`, and `analytics.admin.aggregate`.
