package com.echoarchive.analytics.domain.service;

import com.echoarchive.analytics.config.AnalyticsProperties;
import com.echoarchive.analytics.domain.model.AnalyticsModels.*;
import com.echoarchive.analytics.domain.port.AnalyticsAuthorizationPort;
import com.echoarchive.analytics.domain.port.AnalyticsCachePort;
import com.echoarchive.analytics.domain.port.AnalyticsRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Authorized live analytics query orchestrator with strict tenant isolation,
 * scope-keyed caching, small-group suppression, and date-range validation.
 */
@Service
public class AnalyticsQueryService {

    private final AnalyticsRepository repository;
    private final AnalyticsAuthorizationPort authorizationPort;
    private final MetricCalculationService calc;
    private final AnalyticsCachePort cache;
    private final AnalyticsProperties properties;
    private final MeterRegistry meterRegistry;

    public AnalyticsQueryService(
        AnalyticsRepository repository,
        AnalyticsAuthorizationPort authorizationPort,
        MetricCalculationService calc,
        AnalyticsCachePort cache,
        AnalyticsProperties properties,
        @Nullable MeterRegistry meterRegistry
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.calc = calc;
        this.cache = cache;
        this.properties = properties;
        this.meterRegistry = meterRegistry;
    }

    public OrganizationOverviewMetrics getOrganizationOverview(UUID userId, boolean admin, AnalyticsFilter rawFilter) {
        AnalyticsFilter f = validateAndNormalizeOrgFilter(rawFilter);
        authorizationPort.assertPermission(userId, f.organizationId(), "analytics.organization.read", admin);
        return timed("organization.overview", () -> cache.getOrCompute(
            key("org-overview", userId, admin, f),
            () -> new OrganizationOverviewMetrics(
                f.organizationId(),
                new AnalyticsPeriod(f.from(), f.to(), f.timezone()),
                java.time.Instant.now(),
                repository.queryArchiveAnalytics(f, true),
                repository.queryMediaAnalytics(f),
                repository.queryLanguageCoverage(f, false),
                repository.queryGeographicCoverage(f, properties.getPublicMinGroupSize(), false),
                repository.queryHistoricalCoverage(f, false),
                repository.queryCommunityAnalytics(f),
                repository.queryDiscoveryAnalytics(f),
                repository.queryResearchEngagement(f)
            )
        ));
    }

    public ArchiveAnalyticsMetrics getOrganizationArchive(UUID userId, boolean admin, AnalyticsFilter rawFilter) {
        AnalyticsFilter f = validateAndNormalizeOrgFilter(rawFilter);
        authorizationPort.assertPermission(userId, f.organizationId(), "analytics.organization.read", admin);
        return timed("organization.archive", () -> cache.getOrCompute(
            key("org-archive", userId, admin, f),
            () -> repository.queryArchiveAnalytics(f, true)
        ));
    }

    public MediaAnalyticsMetrics getOrganizationMedia(UUID userId, boolean admin, AnalyticsFilter rawFilter) {
        AnalyticsFilter f = validateAndNormalizeOrgFilter(rawFilter);
        authorizationPort.assertPermission(userId, f.organizationId(), "analytics.organization.read", admin);
        return timed("organization.media", () -> cache.getOrCompute(
            key("org-media", userId, admin, f),
            () -> repository.queryMediaAnalytics(f)
        ));
    }

    public GeographicCoverageMetrics getOrganizationGeography(UUID userId, boolean admin, AnalyticsFilter rawFilter) {
        AnalyticsFilter f = validateAndNormalizeOrgFilter(rawFilter);
        authorizationPort.assertPermission(userId, f.organizationId(), "analytics.organization.read", admin);
        return timed("organization.geography", () -> cache.getOrCompute(
            key("org-geo", userId, admin, f),
            () -> {
                GeographicCoverageMetrics raw = repository.queryGeographicCoverage(f, properties.getPublicMinGroupSize(), false);
                return new GeographicCoverageMetrics(
                    raw.period(), raw.generatedAt(), raw.coverageDisclaimer(),
                    raw.countriesCovered(), raw.regionsCovered(),
                    raw.exactOrLocalityLocations(), raw.approximateLocations(),
                    raw.unknownLocationRecords(), raw.restrictedLocationsSuppressed(),
                    calc.suppressSmallGroups(raw.documentedCoverageByRegion(), properties.getPublicMinGroupSize(), true)
                );
            }
        ));
    }

    public LanguageCoverageMetrics getOrganizationLanguages(UUID userId, boolean admin, AnalyticsFilter rawFilter) {
        AnalyticsFilter f = validateAndNormalizeOrgFilter(rawFilter);
        authorizationPort.assertPermission(userId, f.organizationId(), "analytics.organization.read", admin);
        return timed("organization.languages", () -> cache.getOrCompute(
            key("org-lang", userId, admin, f),
            () -> repository.queryLanguageCoverage(f, false)
        ));
    }

    public HistoricalCoverageMetrics getOrganizationHistory(UUID userId, boolean admin, AnalyticsFilter rawFilter) {
        AnalyticsFilter f = validateAndNormalizeOrgFilter(rawFilter);
        authorizationPort.assertPermission(userId, f.organizationId(), "analytics.organization.read", admin);
        return timed("organization.history", () -> cache.getOrCompute(
            key("org-hist", userId, admin, f),
            () -> repository.queryHistoricalCoverage(f, false)
        ));
    }

    public CommunityAnalyticsMetrics getOrganizationCommunity(UUID userId, boolean admin, AnalyticsFilter rawFilter) {
        AnalyticsFilter f = validateAndNormalizeOrgFilter(rawFilter);
        authorizationPort.assertPermission(userId, f.organizationId(), "analytics.community.read", admin);
        return timed("organization.community", () -> cache.getOrCompute(
            key("org-comm", userId, admin, f),
            () -> repository.queryCommunityAnalytics(f)
        ));
    }

    public DiscoveryAnalyticsMetrics getOrganizationDiscovery(UUID userId, boolean admin, AnalyticsFilter rawFilter) {
        AnalyticsFilter f = validateAndNormalizeOrgFilter(rawFilter);
        authorizationPort.assertPermission(userId, f.organizationId(), "analytics.discovery.read", admin);
        return timed("organization.discovery", () -> cache.getOrCompute(
            key("org-disc", userId, admin, f),
            () -> repository.queryDiscoveryAnalytics(f)
        ));
    }

    public ResearchEngagementMetrics getOrganizationResearch(UUID userId, boolean admin, AnalyticsFilter rawFilter) {
        AnalyticsFilter f = validateAndNormalizeOrgFilter(rawFilter);
        authorizationPort.assertPermission(userId, f.organizationId(), "analytics.research.read", admin);
        return timed("organization.research", () -> cache.getOrCompute(
            key("org-res", userId, admin, f),
            () -> repository.queryResearchEngagement(f)
        ));
    }

    public ContributorPersonalMetrics getMyContributorMetrics(UUID userId, LocalDate from, LocalDate to, String timezone) {
        authorizationPort.assertUserActive(userId);
        AnalyticsPeriod period = calc.resolveAndValidatePeriod(
            from, to, properties.getDefaultDateRangeDays(), properties.getMaxDateRangeDays(), timezone
        );
        return repository.queryContributorPersonalMetrics(userId, period.from(), period.to());
    }

    public PlatformOverviewMetrics getPlatformOverview(UUID userId, boolean admin, LocalDate from, LocalDate to, String timezone) {
        authorizationPort.assertPermission(userId, null, "analytics.platform.read", admin);
        AnalyticsPeriod period = calc.resolveAndValidatePeriod(
            from, to, properties.getDefaultDateRangeDays(), properties.getMaxDateRangeDays(), timezone
        );
        return timed("platform.overview", () -> cache.getOrCompute(
            key("plat-overview", userId, admin, period),
            () -> repository.queryPlatformOverview(period.from(), period.to())
        ));
    }

    public PublicOverviewMetrics getPublicOverview(UUID userId, boolean admin, LocalDate from, LocalDate to, String timezone) {
        authorizationPort.assertPermission(userId, null, "analytics.public.read", admin);
        AnalyticsPeriod period = calc.resolveAndValidatePeriod(
            from, to, properties.getDefaultDateRangeDays(), properties.getMaxDateRangeDays(), timezone
        );
        return timed("public.overview", () -> cache.getOrCompute(
            key("pub-overview", period),
            () -> {
                PublicOverviewMetrics raw = repository.queryPublicOverview(period.from(), period.to(), properties.getPublicMinGroupSize());
                int min = properties.getPublicMinGroupSize();
                return new PublicOverviewMetrics(
                    raw.period(), raw.generatedAt(), raw.publicPublishedRecords(), raw.publicCollections(),
                    raw.documentedLanguages(), raw.documentedRegions(),
                    calc.suppressSmallGroups(raw.byCategory(), min, true),
                    calc.suppressSmallGroups(raw.byLanguage(), min, true),
                    calc.suppressSmallGroups(raw.byRegion(), min, true),
                    calc.suppressSmallGroups(raw.byPeriod(), min, true)
                );
            }
        ));
    }

    public List<MetricDefinition> listMetricDefinitions(UUID userId) {
        authorizationPort.assertUserActive(userId);
        return repository.listMetricDefinitions();
    }

    private AnalyticsFilter validateAndNormalizeOrgFilter(AnalyticsFilter raw) {
        if (raw == null || raw.organizationId() == null) {
            throw new IllegalArgumentException("organizationId is required for organization analytics");
        }
        AnalyticsPeriod p = calc.resolveAndValidatePeriod(
            raw.from(), raw.to(), properties.getDefaultDateRangeDays(), properties.getMaxDateRangeDays(), raw.timezone()
        );
        return new AnalyticsFilter(
            raw.organizationId(), p.from(), p.to(), raw.collectionId(), raw.categoryId(),
            raw.languageCode(), raw.regionId(), raw.historicalPeriodId(), raw.publicationStatus(), p.timezone()
        );
    }

    private String key(Object... parts) {
        return "an:" + Arrays.deepHashCode(parts);
    }

    private <T> T timed(String metricSuffix, java.util.function.Supplier<T> fn) {
        long start = System.currentTimeMillis();
        try {
            return fn.get();
        } finally {
            if (meterRegistry != null) {
                meterRegistry.timer("analytics.query.duration", "endpoint", metricSuffix)
                    .record(System.currentTimeMillis() - start, java.util.concurrent.TimeUnit.MILLISECONDS);
            }
        }
    }
}
