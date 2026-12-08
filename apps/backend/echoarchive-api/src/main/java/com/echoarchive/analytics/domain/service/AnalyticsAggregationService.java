package com.echoarchive.analytics.domain.service;

import com.echoarchive.analytics.config.AnalyticsProperties;
import com.echoarchive.analytics.domain.model.AnalyticsEnums.*;
import com.echoarchive.analytics.domain.model.AnalyticsModels.*;
import com.echoarchive.analytics.domain.port.AnalyticsCachePort;
import com.echoarchive.analytics.domain.port.AnalyticsRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.lang.Nullable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Computes reproducible daily and monthly analytics snapshots across active organizations and platform scopes.
 */
@Service
public class AnalyticsAggregationService {

    private final AnalyticsRepository repository;
    private final AnalyticsCachePort cache;
    private final AnalyticsProperties properties;
    private final MeterRegistry meterRegistry;

    public AnalyticsAggregationService(
        AnalyticsRepository repository,
        AnalyticsCachePort cache,
        AnalyticsProperties properties,
        @Nullable MeterRegistry meterRegistry
    ) {
        this.repository = repository;
        this.cache = cache;
        this.properties = properties;
        this.meterRegistry = meterRegistry;
    }

    @Transactional
    public AggregationJob runAggregation(PeriodType periodType, LocalDate periodStart, LocalDate periodEnd, UUID requestedBy, boolean platformAdmin) {
        if (requestedBy != null && !platformAdmin) {
            throw new AccessDeniedException("Only platform operators may trigger global analytics aggregation");
        }
        PeriodType resolvedType = periodType != null ? periodType : PeriodType.DAILY;
        LocalDate end = periodEnd != null ? periodEnd : LocalDate.now();
        LocalDate start = periodStart != null ? periodStart : (resolvedType == PeriodType.MONTHLY ? end.withDayOfMonth(1) : end.minusDays(1));
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("periodStart cannot exceed periodEnd");
        }

        Instant started = Instant.now();
        AggregationJob job = repository.saveAggregationJob(new AggregationJob(
            UUID.randomUUID(),
            "SNAPSHOT_" + resolvedType.name(),
            resolvedType,
            start,
            end,
            AggregationJobStatus.RUNNING,
            0,
            null,
            requestedBy,
            started,
            null,
            started
        ));

        try {
            int written = 0;
            List<UUID> orgIds = repository.listActiveOrganizationIds();
            for (UUID orgId : orgIds) {
                AnalyticsFilter filter = new AnalyticsFilter(orgId, start, end, null, null, null, null, null, null, "UTC");
                ArchiveAnalyticsMetrics archive = repository.queryArchiveAnalytics(filter, true);
                MediaAnalyticsMetrics media = repository.queryMediaAnalytics(filter);
                CommunityAnalyticsMetrics community = repository.queryCommunityAnalytics(filter);
                DiscoveryAnalyticsMetrics discovery = repository.queryDiscoveryAnalytics(filter);
                LanguageCoverageMetrics lang = repository.queryLanguageCoverage(filter, false);

                written += upsertOrgMetric(orgId, resolvedType, start, end, "archive.total_records", archive.totalRecords(), archive.totalRecords());
                written += upsertOrgMetric(orgId, resolvedType, start, end, "archive.published_records", archive.publishedRecords(), archive.totalRecords());
                if (archive.publicationRate() != null) {
                    written += upsertOrgMetric(orgId, resolvedType, start, end, "archive.publication_rate", archive.publicationRate(), archive.totalRecords());
                }
                if (media.processingSuccessRate() != null) {
                    written += upsertOrgMetric(orgId, resolvedType, start, end, "media.processing_success_rate", media.processingSuccessRate(), media.completedJobs() + media.failedJobs());
                }
                if (lang.translationCoverageRate() != null) {
                    written += upsertOrgMetric(orgId, resolvedType, start, end, "language.translation_coverage", lang.translationCoverageRate(), lang.totalTranscriptions());
                }
                written += upsertOrgMetric(orgId, resolvedType, start, end, "community.approved_contributions", community.approvedContributions(), community.submittedContributions());
                if (discovery.citationValidityRate() != null) {
                    written += upsertOrgMetric(orgId, resolvedType, start, end, "discovery.citation_validity_rate", discovery.citationValidityRate(), discovery.evaluatedCitations());
                }
            }

            PlatformOverviewMetrics platform = repository.queryPlatformOverview(start, end);
            repository.upsertSnapshot(new AnalyticsSnapshot(
                UUID.randomUUID(), null, AnalyticsScope.PLATFORM, "archive.total_records",
                resolvedType, start, end, "ALL", "ALL",
                BigDecimal.valueOf(platform.totalArchiveRecords()), platform.totalArchiveRecords(), Instant.now(), 1
            ));
            written++;

            cache.invalidateAll();
            AggregationJob completed = new AggregationJob(
                job.id(), job.jobType(), job.periodType(), job.periodStart(), job.periodEnd(),
                AggregationJobStatus.COMPLETED, written, null, job.requestedBy(),
                job.startedAt(), Instant.now(), job.createdAt()
            );
            recordDuration(started);
            return repository.saveAggregationJob(completed);
        } catch (Exception ex) {
            if (meterRegistry != null) {
                meterRegistry.counter("analytics.aggregation.failed").increment();
            }
            AggregationJob failed = new AggregationJob(
                job.id(), job.jobType(), job.periodType(), job.periodStart(), job.periodEnd(),
                AggregationJobStatus.FAILED, 0, ex.getMessage(), job.requestedBy(),
                job.startedAt(), Instant.now(), job.createdAt()
            );
            repository.saveAggregationJob(failed);
            throw ex;
        }
    }

    public List<AggregationJob> listJobs(boolean platformAdmin, int limit) {
        if (!platformAdmin) {
            throw new AccessDeniedException("Platform operator role required");
        }
        return repository.listAggregationJobs(Math.min(Math.max(limit, 1), 100));
    }

    public AggregationJob getJob(UUID jobId, boolean platformAdmin) {
        if (!platformAdmin) {
            throw new AccessDeniedException("Platform operator role required");
        }
        return repository.findAggregationJobById(jobId)
            .orElseThrow(() -> new AnalyticsNotFoundException("Aggregation job not found: " + jobId));
    }

    @Transactional
    public AggregationJob retryJob(UUID jobId, UUID actorId, boolean platformAdmin) {
        AggregationJob existing = getJob(jobId, platformAdmin);
        return runAggregation(existing.periodType(), existing.periodStart(), existing.periodEnd(), actorId, platformAdmin);
    }

    private int upsertOrgMetric(UUID orgId, PeriodType periodType, LocalDate start, LocalDate end, String key, double val, long sampleCount) {
        repository.upsertSnapshot(new AnalyticsSnapshot(
            UUID.randomUUID(), orgId, AnalyticsScope.ORGANIZATION, key,
            periodType, start, end, "ALL", "ALL",
            BigDecimal.valueOf(val), sampleCount, Instant.now(), 1
        ));
        return 1;
    }

    private void recordDuration(Instant started) {
        if (meterRegistry != null) {
            long ms = Math.max(0L, Instant.now().toEpochMilli() - started.toEpochMilli());
            meterRegistry.timer("analytics.aggregation.duration").record(ms, java.util.concurrent.TimeUnit.MILLISECONDS);
        }
    }
}
