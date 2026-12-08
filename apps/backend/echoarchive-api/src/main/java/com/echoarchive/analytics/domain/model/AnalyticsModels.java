package com.echoarchive.analytics.domain.model;

import com.echoarchive.analytics.domain.model.AnalyticsEnums.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class AnalyticsModels {

    private AnalyticsModels() {}

    public record AnalyticsPeriod(
        LocalDate from,
        LocalDate to,
        String timezone
    ) {}

    public record AnalyticsFilter(
        UUID organizationId,
        LocalDate from,
        LocalDate to,
        UUID collectionId,
        UUID categoryId,
        String languageCode,
        UUID regionId,
        UUID historicalPeriodId,
        String publicationStatus,
        String timezone
    ) {}

    public record DimensionCount(
        String dimensionKey,
        String dimensionLabel,
        Long count,
        boolean suppressed,
        String note
    ) {}

    public record TimeSeriesPoint(
        String periodLabel,
        long primaryCount,
        long secondaryCount
    ) {}

    public record MetricDefinition(
        String metricKey,
        String category,
        String displayName,
        String description,
        String formula,
        String numeratorDefinition,
        String denominatorDefinition,
        String unit
    ) {}

    public record AnalyticsEvent(
        UUID id,
        String eventId,
        AnalyticsEventType eventType,
        UUID organizationId,
        UUID archiveRecordId,
        UUID actorId,
        String sessionId,
        String source,
        int schemaVersion,
        Instant occurredAt,
        Map<String, Object> metadata,
        Instant retentionUntil
    ) {}

    public record AnalyticsSnapshot(
        UUID id,
        UUID organizationId,
        AnalyticsScope scopeType,
        String metricKey,
        PeriodType periodType,
        LocalDate periodStart,
        LocalDate periodEnd,
        String dimensionType,
        String dimensionValue,
        BigDecimal metricValue,
        long sampleCount,
        Instant calculatedAt,
        int calculationVersion
    ) {}

    public record AggregationJob(
        UUID id,
        String jobType,
        PeriodType periodType,
        LocalDate periodStart,
        LocalDate periodEnd,
        AggregationJobStatus status,
        int snapshotsWritten,
        String errorMessage,
        UUID requestedBy,
        Instant startedAt,
        Instant completedAt,
        Instant createdAt
    ) {}

    public record ArchiveAnalyticsMetrics(
        AnalyticsPeriod period,
        Instant generatedAt,
        long totalRecords,
        long publishedRecords,
        long pendingReviewRecords,
        long approvedRecords,
        long rejectedRecords,
        long archivedRecords,
        long publicRecords,
        long restrictedRecords,
        long totalCollections,
        Double publicationRate,
        Double avgSubmissionToPublicationHours,
        Double previousPeriodRecordGrowthPct,
        List<DimensionCount> byCategory,
        List<DimensionCount> byStatus,
        List<TimeSeriesPoint> createdOverTime
    ) {}

    public record MediaAnalyticsMetrics(
        AnalyticsPeriod period,
        Instant generatedAt,
        long totalUploadedAssets,
        long completedJobs,
        long failedJobs,
        long queuedOrRunningJobs,
        long retriedJobs,
        long reviewPendingResults,
        long humanApprovedResults,
        long ocrCompletedAssets,
        long transcribedAssets,
        Double processingSuccessRate,
        Double avgProcessingDurationSeconds,
        List<DimensionCount> byMediaType
    ) {}

    public record GeographicCoverageMetrics(
        AnalyticsPeriod period,
        Instant generatedAt,
        String coverageDisclaimer,
        long countriesCovered,
        long regionsCovered,
        long exactOrLocalityLocations,
        long approximateLocations,
        long unknownLocationRecords,
        long restrictedLocationsSuppressed,
        List<DimensionCount> documentedCoverageByRegion
    ) {}

    public record LanguageCoverageMetrics(
        AnalyticsPeriod period,
        Instant generatedAt,
        long distinctLanguages,
        long distinctDialects,
        long missingLanguageRecords,
        long multilingualCollections,
        long totalTranscriptions,
        long humanReviewedTranscriptions,
        long unreviewedMachineTranscriptions,
        long approvedTranslations,
        Double translationCoverageRate,
        List<DimensionCount> byLanguage,
        List<DimensionCount> byDialect
    ) {}

    public record HistoricalCoverageMetrics(
        AnalyticsPeriod period,
        Instant generatedAt,
        long recordsWithHistoricalPeriod,
        long exactDateEvents,
        long approximateDateEvents,
        long rangeDateEvents,
        long unknownDateEvents,
        long conflictingDateEvents,
        List<DimensionCount> byPeriod,
        List<DimensionCount> byDatePrecision
    ) {}

    public record CommunityAnalyticsMetrics(
        AnalyticsPeriod period,
        Instant generatedAt,
        long activeContributors,
        long newContributors,
        long submittedContributions,
        long approvedContributions,
        long rejectedContributions,
        long pendingReviewContributions,
        long discussionsCreated,
        long commentsAndAnnotations,
        long openModerationReports,
        long resolvedModerationReports,
        Double contributionApprovalRate,
        Double avgReviewHours,
        List<TimeSeriesPoint> contributionTrend
    ) {}

    public record DiscoveryAnalyticsMetrics(
        AnalyticsPeriod period,
        Instant generatedAt,
        long keywordSearches,
        long semanticSearches,
        long hybridSearches,
        long zeroResultSearches,
        long aiQuestionsSubmitted,
        long successfulAiAnswers,
        long insufficientEvidenceAnswers,
        long citedAnswers,
        long validCitations,
        long evaluatedCitations,
        long helpfulFeedbackCount,
        long notHelpfulFeedbackCount,
        Double citationCoverageRate,
        Double citationValidityRate,
        Double abstentionRate,
        Double avgRetrievalLatencyMs,
        Double avgGenerationLatencyMs,
        Double latestPrecisionAtK,
        Double latestRecallAtK,
        Double latestMrr
    ) {}

    public record ResearchEngagementMetrics(
        AnalyticsPeriod period,
        Instant generatedAt,
        long archiveRecordViews,
        long distinctRecordsViewed,
        long sourceDocumentOpenings,
        long mediaPlaybackSessions,
        long searchesLeadingToDiscovery,
        long researchSessions,
        long returningVisitorsPermitted
    ) {}

    public record OrganizationOverviewMetrics(
        UUID organizationId,
        AnalyticsPeriod period,
        Instant generatedAt,
        ArchiveAnalyticsMetrics archive,
        MediaAnalyticsMetrics media,
        LanguageCoverageMetrics languages,
        GeographicCoverageMetrics geography,
        HistoricalCoverageMetrics history,
        CommunityAnalyticsMetrics community,
        DiscoveryAnalyticsMetrics discovery,
        ResearchEngagementMetrics research
    ) {}

    public record PlatformOverviewMetrics(
        AnalyticsPeriod period,
        Instant generatedAt,
        long totalOrganizations,
        long activeOrganizations,
        long totalArchiveRecords,
        long publishedArchiveRecords,
        long totalUploadedAssets,
        long failedProcessingJobs,
        long totalSearches,
        long totalAiQuestions,
        long aiProviderFailures,
        long totalCommunityContributions,
        long totalStorageBytes,
        long distinctLanguages,
        long distinctRegions
    ) {}

    public record PublicOverviewMetrics(
        AnalyticsPeriod period,
        Instant generatedAt,
        long publicPublishedRecords,
        long publicCollections,
        long documentedLanguages,
        long documentedRegions,
        List<DimensionCount> byCategory,
        List<DimensionCount> byLanguage,
        List<DimensionCount> byRegion,
        List<DimensionCount> byPeriod
    ) {}

    public record ContributorPersonalMetrics(
        UUID userId,
        AnalyticsPeriod period,
        Instant generatedAt,
        long submittedContributions,
        long approvedContributions,
        long pendingReviewContributions,
        long rejectedContributions,
        long discussionsAndComments,
        long annotationsCreated
    ) {}

    public record ReportJob(
        UUID id,
        UUID organizationId,
        UUID requesterId,
        AnalyticsScope scopeType,
        ReportTemplate template,
        ReportFormat format,
        ReportJobStatus status,
        Map<String, Object> filterState,
        int rowCount,
        String errorMessage,
        Instant createdAt,
        Instant completedAt,
        Instant expiresAt
    ) {}

    public record ReportFile(
        UUID id,
        UUID reportJobId,
        String filename,
        String contentType,
        long byteSize,
        String checksumSha256,
        String storageBackend,
        String storageKey,
        byte[] payloadBytes,
        Instant createdAt,
        Instant expiresAt
    ) {}

    public record ReportPayloadRow(
        String section,
        String metricKey,
        String label,
        String value,
        String note
    ) {}

    public record GeneratedReport(
        String filename,
        String contentType,
        byte[] bytes,
        int rowCount
    ) {}

    public record ReportTemplateInfo(
        ReportTemplate template,
        String title,
        String description,
        List<ReportFormat> supportedFormats
    ) {}
}
