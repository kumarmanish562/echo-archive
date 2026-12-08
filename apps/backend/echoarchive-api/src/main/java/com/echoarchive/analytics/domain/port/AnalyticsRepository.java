package com.echoarchive.analytics.domain.port;

import com.echoarchive.analytics.domain.model.AnalyticsEnums.*;
import com.echoarchive.analytics.domain.model.AnalyticsModels.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AnalyticsRepository {

    List<MetricDefinition> listMetricDefinitions();

    boolean insertEventIfAbsent(AnalyticsEvent event);

    int deleteExpiredEvents(Instant now);

    void upsertSnapshot(AnalyticsSnapshot snapshot);

    AggregationJob saveAggregationJob(AggregationJob job);

    Optional<AggregationJob> findAggregationJobById(UUID jobId);

    List<AggregationJob> listAggregationJobs(int limit);

    ArchiveAnalyticsMetrics queryArchiveAnalytics(AnalyticsFilter filter, boolean includeRestricted);

    MediaAnalyticsMetrics queryMediaAnalytics(AnalyticsFilter filter);

    GeographicCoverageMetrics queryGeographicCoverage(AnalyticsFilter filter, int minGroupSize, boolean publicOnly);

    LanguageCoverageMetrics queryLanguageCoverage(AnalyticsFilter filter, boolean publicOnly);

    HistoricalCoverageMetrics queryHistoricalCoverage(AnalyticsFilter filter, boolean publicOnly);

    CommunityAnalyticsMetrics queryCommunityAnalytics(AnalyticsFilter filter);

    DiscoveryAnalyticsMetrics queryDiscoveryAnalytics(AnalyticsFilter filter);

    ResearchEngagementMetrics queryResearchEngagement(AnalyticsFilter filter);

    PlatformOverviewMetrics queryPlatformOverview(LocalDate from, LocalDate to);

    PublicOverviewMetrics queryPublicOverview(LocalDate from, LocalDate to, int minGroupSize);

    ContributorPersonalMetrics queryContributorPersonalMetrics(UUID userId, LocalDate from, LocalDate to);

    List<UUID> listActiveOrganizationIds();

    ReportJob saveReportJob(ReportJob job);

    Optional<ReportJob> findReportJobById(UUID reportJobId);

    List<ReportJob> listAuthorizedReportJobs(UUID userId, UUID organizationId, boolean platformAdmin, int limit);

    int expireOldReportJobs(Instant now);

    void recordExportAudit(UUID reportJobId, UUID organizationId, UUID actorId, String action, String filterJson);
}
