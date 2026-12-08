# Architecture

Module `com.echoarchive.analytics` integrates inside the EchoArchive modular monolith:
- `api`: `OrganizationAnalyticsController`, `PlatformAnalyticsController`, `PublicAnalyticsController`, `ReportController`, `AnalyticsEventController`, `AnalyticsExceptionHandler` (RFC 9457).
- `domain/model` & `domain/port`: domain models (`OrganizationOverviewMetrics`, `PlatformOverviewMetrics`, `PublicOverviewMetrics`, `AnalyticsEvent`, `AnalyticsSnapshot`, `ReportJob`, `ReportFile`), `AnalyticsRepository`, `AnalyticsAuthorizationPort`, `AnalyticsCachePort`, `AnalyticsReportGenerator`, `ReportStoragePort`.
- `domain/service`: `MetricCalculationService`, `AnalyticsEventService`, `AnalyticsAggregationService`, `AnalyticsQueryService`, `ReportService`.
- `infrastructure`: `JdbcAnalyticsRepository`, `LiveAnalyticsAuthorizationAdapter`, `InMemoryAnalyticsCache`, `CsvAnalyticsReportGenerator`, `PdfAnalyticsReportGenerator`, `DatabaseReportStorageAdapter`, `AnalyticsScheduler`, and optional `AnalyticsKafkaEventConsumer` (`analytics.kafka-enabled`).
