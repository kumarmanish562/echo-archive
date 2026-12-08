package com.echoarchive.analytics.domain.service;

import com.echoarchive.analytics.config.AnalyticsProperties;
import com.echoarchive.analytics.domain.model.AnalyticsEnums.*;
import com.echoarchive.analytics.domain.model.AnalyticsModels.*;
import com.echoarchive.analytics.domain.port.*;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Orchestrates CSV & PDF analytics report generation lifecycle, retention expiration,
 * authorization re-checking on download, and export auditing.
 */
@Service
public class ReportService {

    private final AnalyticsRepository repository;
    private final AnalyticsQueryService queryService;
    private final AnalyticsAuthorizationPort authorizationPort;
    private final ReportStoragePort storagePort;
    private final Map<ReportFormat, AnalyticsReportGenerator> generators;
    private final AnalyticsProperties properties;
    private final MeterRegistry meterRegistry;

    public ReportService(
        AnalyticsRepository repository,
        AnalyticsQueryService queryService,
        AnalyticsAuthorizationPort authorizationPort,
        ReportStoragePort storagePort,
        List<AnalyticsReportGenerator> generatorList,
        AnalyticsProperties properties,
        @Nullable MeterRegistry meterRegistry
    ) {
        this.repository = repository;
        this.queryService = queryService;
        this.authorizationPort = authorizationPort;
        this.storagePort = storagePort;
        this.generators = new EnumMap<>(ReportFormat.class);
        for (AnalyticsReportGenerator gen : generatorList) {
            this.generators.put(gen.supportedFormat(), gen);
        }
        this.properties = properties;
        this.meterRegistry = meterRegistry;
    }

    @Transactional
    public ReportJob createAndGenerateReport(
        UUID userId,
        boolean platformAdmin,
        AnalyticsScope scope,
        UUID organizationId,
        ReportTemplate template,
        ReportFormat format,
        AnalyticsFilter filter
    ) {
        if (!properties.isReportsEnabled()) {
            throw new IllegalStateException("Analytics report generation is disabled");
        }
        AnalyticsScope resolvedScope = scope != null ? scope : AnalyticsScope.ORGANIZATION;
        if (resolvedScope == AnalyticsScope.PLATFORM) {
            authorizationPort.assertPermission(userId, null, "analytics.platform.read", platformAdmin);
        } else if (resolvedScope == AnalyticsScope.ORGANIZATION) {
            if (organizationId == null) {
                throw new IllegalArgumentException("organizationId is required for organization reports");
            }
            authorizationPort.assertPermission(userId, organizationId, "analytics.export", platformAdmin);
        } else {
            authorizationPort.assertPermission(userId, null, "analytics.public.read", platformAdmin);
        }

        AnalyticsReportGenerator generator = generators.get(format);
        if (generator == null) {
            throw new IllegalArgumentException("Unsupported report format: " + format);
        }

        Instant now = Instant.now();
        Instant expiresAt = now.plus(Math.max(properties.getReportRetentionDays(), 1), ChronoUnit.DAYS);
        Map<String, Object> filterMap = new LinkedHashMap<>();
        if (filter != null) {
            if (filter.from() != null) filterMap.put("from", filter.from().toString());
            if (filter.to() != null) filterMap.put("to", filter.to().toString());
            if (filter.collectionId() != null) filterMap.put("collectionId", filter.collectionId().toString());
        }

        ReportJob job = repository.saveReportJob(new ReportJob(
            UUID.randomUUID(),
            organizationId,
            userId,
            resolvedScope,
            template,
            format,
            ReportJobStatus.GENERATING,
            filterMap,
            0,
            null,
            now,
            null,
            expiresAt
        ));

        long started = System.currentTimeMillis();
        try {
            List<ReportPayloadRow> rows = buildRows(userId, platformAdmin, resolvedScope, organizationId, template, filter);
            if (rows.size() > properties.getReportMaxRows()) {
                rows = rows.subList(0, properties.getReportMaxRows());
            }
            GeneratedReport generated = generator.generate(job, rows);
            String sha256 = sha256Hex(generated.bytes());

            ReportFile file = new ReportFile(
                UUID.randomUUID(),
                job.id(),
                generated.filename(),
                generated.contentType(),
                generated.bytes().length,
                sha256,
                "DB_INLINE",
                "analytics-reports/" + job.id() + "/" + generated.filename(),
                generated.bytes(),
                Instant.now(),
                expiresAt
            );
            storagePort.store(file);

            ReportJob completed = new ReportJob(
                job.id(), job.organizationId(), job.requesterId(), job.scopeType(), job.template(), job.format(),
                ReportJobStatus.COMPLETED, job.filterState(), generated.rowCount(), null,
                job.createdAt(), Instant.now(), expiresAt
            );
            repository.saveReportJob(completed);
            repository.recordExportAudit(job.id(), organizationId, userId, "CREATED", filterMap.toString());
            if (meterRegistry != null) {
                meterRegistry.timer("analytics.report.generation.duration")
                    .record(System.currentTimeMillis() - started, java.util.concurrent.TimeUnit.MILLISECONDS);
            }
            return completed;
        } catch (Exception ex) {
            if (meterRegistry != null) {
                meterRegistry.counter("analytics.report.generation.failed").increment();
            }
            ReportJob failed = new ReportJob(
                job.id(), job.organizationId(), job.requesterId(), job.scopeType(), job.template(), job.format(),
                ReportJobStatus.FAILED, job.filterState(), 0, ex.getMessage(),
                job.createdAt(), Instant.now(), expiresAt
            );
            repository.saveReportJob(failed);
            throw ex;
        }
    }

    public List<ReportJob> listAuthorizedReports(UUID userId, UUID organizationId, boolean platformAdmin, int limit) {
        authorizationPort.assertUserActive(userId);
        if (organizationId != null) {
            authorizationPort.assertPermission(userId, organizationId, "analytics.export", platformAdmin);
        }
        return repository.listAuthorizedReportJobs(userId, organizationId, platformAdmin, Math.min(Math.max(limit, 1), 100));
    }

    public ReportJob getReportJob(UUID userId, UUID reportId, boolean platformAdmin) {
        ReportJob job = repository.findReportJobById(reportId)
            .orElseThrow(() -> new AnalyticsNotFoundException("Report job not found: " + reportId));
        authorizationPort.assertReportDownloadAuthorized(userId, job, platformAdmin);
        return job;
    }

    @Transactional
    public ReportFile downloadReport(UUID userId, UUID reportId, boolean platformAdmin) {
        ReportJob job = getReportJob(userId, reportId, platformAdmin);
        if (job.status() == ReportJobStatus.EXPIRED || (job.expiresAt() != null && Instant.now().isAfter(job.expiresAt()))) {
            throw new AnalyticsConflictException("Report has expired and is no longer available for download");
        }
        if (job.status() != ReportJobStatus.COMPLETED) {
            throw new AnalyticsConflictException("Report is not ready for download (status=" + job.status() + ")");
        }
        ReportFile file = storagePort.loadByReportJobId(reportId)
            .orElseThrow(() -> new AnalyticsNotFoundException("Report file missing or expired: " + reportId));
        repository.recordExportAudit(job.id(), job.organizationId(), userId, "DOWNLOADED", job.filterState().toString());
        if (meterRegistry != null) {
            meterRegistry.counter("analytics.export.downloaded").increment();
        }
        return file;
    }

    @Transactional
    public void deleteReport(UUID userId, UUID reportId, boolean platformAdmin) {
        ReportJob job = getReportJob(userId, reportId, platformAdmin);
        ReportJob expired = new ReportJob(
            job.id(), job.organizationId(), job.requesterId(), job.scopeType(), job.template(), job.format(),
            ReportJobStatus.EXPIRED, job.filterState(), job.rowCount(), "Deleted by authorized requester",
            job.createdAt(), job.completedAt(), Instant.now()
        );
        repository.saveReportJob(expired);
        repository.recordExportAudit(job.id(), job.organizationId(), userId, "DELETED", "{}");
    }

    public List<ReportTemplateInfo> listTemplates() {
        return List.of(
            new ReportTemplateInfo(ReportTemplate.ORGANIZATION_MONTHLY, "Organization Monthly Impact Report", "Comprehensive preservation, language, geographic, community & AI metrics", List.of(ReportFormat.CSV, ReportFormat.PDF)),
            new ReportTemplateInfo(ReportTemplate.COLLECTION_PRESERVATION, "Collection Preservation & Digitization Report", "Archive lifecycle counts, processing status, and publication rates", List.of(ReportFormat.CSV, ReportFormat.PDF)),
            new ReportTemplateInfo(ReportTemplate.LANGUAGE_COVERAGE, "Language & Dialect Coverage Report", "Original languages, dialects, transcription and translation coverage", List.of(ReportFormat.CSV, ReportFormat.PDF)),
            new ReportTemplateInfo(ReportTemplate.GEOGRAPHIC_COVERAGE, "Geographic Documentation Coverage Report", "Privacy-safe regional coverage and documentation gap summary", List.of(ReportFormat.CSV, ReportFormat.PDF)),
            new ReportTemplateInfo(ReportTemplate.COMMUNITY_IMPACT, "Community Collaboration Impact Report", "Submitted, approved, and pending contributions and discussions", List.of(ReportFormat.CSV, ReportFormat.PDF)),
            new ReportTemplateInfo(ReportTemplate.AI_DISCOVERY_QUALITY, "Search & AI Discovery Quality Report", "Search activity, citation validity, abstention, and latency", List.of(ReportFormat.CSV, ReportFormat.PDF)),
            new ReportTemplateInfo(ReportTemplate.PLATFORM_OPERATIONAL, "Platform Operational Overview", "Platform-wide organizations, archive totals, and pipeline health", List.of(ReportFormat.CSV, ReportFormat.PDF))
        );
    }

    private List<ReportPayloadRow> buildRows(
        UUID userId,
        boolean platformAdmin,
        AnalyticsScope scope,
        UUID organizationId,
        ReportTemplate template,
        AnalyticsFilter filter
    ) {
        AnalyticsFilter effective = filter != null
            ? new AnalyticsFilter(organizationId, filter.from(), filter.to(), filter.collectionId(), filter.categoryId(), filter.languageCode(), filter.regionId(), filter.historicalPeriodId(), filter.publicationStatus(), filter.timezone())
            : new AnalyticsFilter(organizationId, null, null, null, null, null, null, null, null, "UTC");

        List<ReportPayloadRow> rows = new ArrayList<>();
        if (scope == AnalyticsScope.PLATFORM) {
            PlatformOverviewMetrics p = queryService.getPlatformOverview(userId, platformAdmin, effective.from(), effective.to(), effective.timezone());
            rows.add(new ReportPayloadRow("Platform", "platform.organizations", "Total Organizations", String.valueOf(p.totalOrganizations()), "Active: " + p.activeOrganizations()));
            rows.add(new ReportPayloadRow("Platform", "archive.total_records", "Total Archive Records", String.valueOf(p.totalArchiveRecords()), "Published: " + p.publishedArchiveRecords()));
            rows.add(new ReportPayloadRow("Platform", "media.assets", "Total Uploaded Media Assets", String.valueOf(p.totalUploadedAssets()), "Failed jobs: " + p.failedProcessingJobs()));
            rows.add(new ReportPayloadRow("Platform", "discovery.searches", "Total Search Queries", String.valueOf(p.totalSearches()), "AI questions: " + p.totalAiQuestions()));
            return rows;
        }
        if (scope == AnalyticsScope.PUBLIC) {
            PublicOverviewMetrics pub = queryService.getPublicOverview(userId, platformAdmin, effective.from(), effective.to(), effective.timezone());
            rows.add(new ReportPayloadRow("Public", "public.published_records", "Public Published Records", String.valueOf(pub.publicPublishedRecords()), ""));
            rows.add(new ReportPayloadRow("Public", "public.collections", "Public Collections", String.valueOf(pub.publicCollections()), ""));
            rows.add(new ReportPayloadRow("Public", "public.languages", "Documented Languages", String.valueOf(pub.documentedLanguages()), ""));
            return rows;
        }

        OrganizationOverviewMetrics ov = queryService.getOrganizationOverview(userId, platformAdmin, effective);
        rows.add(new ReportPayloadRow("Archive", "archive.total_records", "Total Active Records", String.valueOf(ov.archive().totalRecords()), ""));
        rows.add(new ReportPayloadRow("Archive", "archive.published_records", "Published Records", String.valueOf(ov.archive().publishedRecords()), "Publication rate: " + ov.archive().publicationRate() + "%"));
        rows.add(new ReportPayloadRow("Media", "media.processing_success_rate", "Media Processing Success Rate", ov.media().processingSuccessRate() == null ? "N/A" : ov.media().processingSuccessRate() + "%", "Completed=" + ov.media().completedJobs() + ", HumanApproved=" + ov.media().humanApprovedResults()));
        rows.add(new ReportPayloadRow("Language", "language.translation_coverage", "Approved Translation Coverage", ov.languages().translationCoverageRate() == null ? "N/A" : ov.languages().translationCoverageRate() + "%", "Languages=" + ov.languages().distinctLanguages() + ", Dialects=" + ov.languages().distinctDialects()));
        rows.add(new ReportPayloadRow("Geography", "geography.regions_covered", "Documented Regions", String.valueOf(ov.geography().regionsCovered()), ov.geography().coverageDisclaimer()));
        rows.add(new ReportPayloadRow("Community", "community.approved_contributions", "Approved Contributions", String.valueOf(ov.community().approvedContributions()), "Pending=" + ov.community().pendingReviewContributions()));
        rows.add(new ReportPayloadRow("Discovery", "discovery.citation_validity_rate", "AI Citation Validity Rate", ov.discovery().citationValidityRate() == null ? "N/A" : ov.discovery().citationValidityRate() + "%", "Searches=" + (ov.discovery().keywordSearches() + ov.discovery().semanticSearches() + ov.discovery().hybridSearches())));
        return rows;
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(bytes);
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception ex) {
            return "";
        }
    }
}
