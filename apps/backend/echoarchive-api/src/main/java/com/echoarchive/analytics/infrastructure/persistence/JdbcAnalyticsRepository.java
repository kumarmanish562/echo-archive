package com.echoarchive.analytics.infrastructure.persistence;

import com.echoarchive.analytics.domain.model.AnalyticsEnums.*;
import com.echoarchive.analytics.domain.model.AnalyticsModels.*;
import com.echoarchive.analytics.domain.port.AnalyticsRepository;
import com.echoarchive.analytics.domain.service.MetricCalculationService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * PostgreSQL & PostGIS operational analytics query and snapshot persistence repository.
 * Reads authoritative source records directly with tenant and visibility isolation.
 */
@Repository
public class JdbcAnalyticsRepository implements AnalyticsRepository {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final MetricCalculationService calc;

    public JdbcAnalyticsRepository(JdbcTemplate jdbc, ObjectMapper objectMapper, MetricCalculationService calc) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
        this.calc = calc;
    }

    @Override
    public List<MetricDefinition> listMetricDefinitions() {
        return jdbc.query(
            """
            SELECT metric_key, category, display_name, description, formula, numerator_definition, denominator_definition, unit
            FROM analytics_metric_definitions WHERE active = TRUE ORDER BY category, metric_key
            """,
            (rs, idx) -> new MetricDefinition(
                rs.getString("metric_key"),
                rs.getString("category"),
                rs.getString("display_name"),
                rs.getString("description"),
                rs.getString("formula"),
                rs.getString("numerator_definition"),
                rs.getString("denominator_definition"),
                rs.getString("unit")
            )
        );
    }

    @Override
    public boolean insertEventIfAbsent(AnalyticsEvent event) {
        int rows = jdbc.update(
            """
            INSERT INTO analytics_events (
                id, event_id, event_type, organization_id, archive_record_id, actor_id,
                session_id, source, schema_version, occurred_at, metadata, retention_until
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?)
            ON CONFLICT (event_id) DO NOTHING
            """,
            event.id() != null ? event.id() : UUID.randomUUID(),
            event.eventId(),
            event.eventType().name(),
            event.organizationId(),
            event.archiveRecordId(),
            event.actorId(),
            event.sessionId(),
            event.source(),
            event.schemaVersion(),
            Timestamp.from(event.occurredAt()),
            toJson(event.metadata()),
            Timestamp.from(event.retentionUntil())
        );
        return rows > 0;
    }

    @Override
    public int deleteExpiredEvents(Instant now) {
        return jdbc.update("DELETE FROM analytics_events WHERE retention_until <= ?", Timestamp.from(now));
    }

    @Override
    public void upsertSnapshot(AnalyticsSnapshot s) {
        jdbc.update(
            """
            INSERT INTO analytics_snapshots (
                id, organization_id, scope_type, metric_key, period_type, period_start, period_end,
                dimension_type, dimension_value, metric_value, sample_count, calculated_at, calculation_version
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (
                COALESCE(organization_id, '00000000-0000-0000-0000-000000000000'::uuid),
                scope_type, metric_key, period_type, period_start, dimension_type, dimension_value
            ) DO UPDATE SET
                metric_value = EXCLUDED.metric_value,
                sample_count = EXCLUDED.sample_count,
                calculated_at = EXCLUDED.calculated_at
            """,
            s.id() != null ? s.id() : UUID.randomUUID(),
            s.organizationId(),
            s.scopeType().name(),
            s.metricKey(),
            s.periodType().name(),
            s.periodStart(),
            s.periodEnd(),
            s.dimensionType(),
            s.dimensionValue(),
            s.metricValue(),
            s.sampleCount(),
            Timestamp.from(s.calculatedAt()),
            s.calculationVersion()
        );
    }

    @Override
    public AggregationJob saveAggregationJob(AggregationJob job) {
        UUID id = job.id() != null ? job.id() : UUID.randomUUID();
        jdbc.update(
            """
            INSERT INTO analytics_aggregation_jobs (
                id, job_type, period_type, period_start, period_end, status,
                snapshots_written, error_message, requested_by, started_at, completed_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                status = EXCLUDED.status,
                snapshots_written = EXCLUDED.snapshots_written,
                error_message = EXCLUDED.error_message,
                completed_at = EXCLUDED.completed_at
            """,
            id, job.jobType(), job.periodType().name(), job.periodStart(), job.periodEnd(),
            job.status().name(), job.snapshotsWritten(), job.errorMessage(), job.requestedBy(),
            toTimestamp(job.startedAt()), toTimestamp(job.completedAt())
        );
        return findAggregationJobById(id).orElse(job);
    }

    @Override
    public Optional<AggregationJob> findAggregationJobById(UUID jobId) {
        return jdbc.query(
            """
            SELECT id, job_type, period_type, period_start, period_end, status,
                   snapshots_written, error_message, requested_by, started_at, completed_at, created_at
            FROM analytics_aggregation_jobs WHERE id = ?
            """,
            (rs, idx) -> new AggregationJob(
                UUID.fromString(rs.getString("id")),
                rs.getString("job_type"),
                PeriodType.valueOf(rs.getString("period_type")),
                rs.getDate("period_start").toLocalDate(),
                rs.getDate("period_end").toLocalDate(),
                AggregationJobStatus.valueOf(rs.getString("status")),
                rs.getInt("snapshots_written"),
                rs.getString("error_message"),
                toUuid(rs.getString("requested_by")),
                toInstant(rs.getTimestamp("started_at")),
                toInstant(rs.getTimestamp("completed_at")),
                toInstant(rs.getTimestamp("created_at"))
            ),
            jobId
        ).stream().findFirst();
    }

    @Override
    public List<AggregationJob> listAggregationJobs(int limit) {
        return jdbc.query(
            """
            SELECT id, job_type, period_type, period_start, period_end, status,
                   snapshots_written, error_message, requested_by, started_at, completed_at, created_at
            FROM analytics_aggregation_jobs ORDER BY created_at DESC LIMIT ?
            """,
            (rs, idx) -> new AggregationJob(
                UUID.fromString(rs.getString("id")),
                rs.getString("job_type"),
                PeriodType.valueOf(rs.getString("period_type")),
                rs.getDate("period_start").toLocalDate(),
                rs.getDate("period_end").toLocalDate(),
                AggregationJobStatus.valueOf(rs.getString("status")),
                rs.getInt("snapshots_written"),
                rs.getString("error_message"),
                toUuid(rs.getString("requested_by")),
                toInstant(rs.getTimestamp("started_at")),
                toInstant(rs.getTimestamp("completed_at")),
                toInstant(rs.getTimestamp("created_at"))
            ),
            limit
        );
    }

    @Override
    public ArchiveAnalyticsMetrics queryArchiveAnalytics(AnalyticsFilter f, boolean includeRestricted) {
        List<Object> params = new ArrayList<>();
        StringBuilder where = new StringBuilder(" WHERE ar.organization_id = ? AND ar.status <> 'DELETED' ");
        params.add(f.organizationId());
        appendArchiveFilters(where, params, f, includeRestricted);

        Map<String, Object> counts = jdbc.queryForMap(
            """
            SELECT COUNT(*) FILTER (WHERE ar.status <> 'REJECTED') AS total_active,
                   COUNT(*) FILTER (WHERE ar.status = 'PUBLISHED') AS published_cnt,
                   COUNT(*) FILTER (WHERE ar.status IN ('SUBMITTED', 'IN_REVIEW')) AS pending_cnt,
                   COUNT(*) FILTER (WHERE ar.status IN ('PUBLISHED', 'APPROVED')) AS approved_cnt,
                   COUNT(*) FILTER (WHERE ar.status = 'REJECTED') AS rejected_cnt,
                   COUNT(*) FILTER (WHERE ar.status = 'ARCHIVED') AS archived_cnt,
                   COUNT(*) FILTER (WHERE ar.visibility = 'PUBLIC' AND ar.status = 'PUBLISHED') AS public_cnt,
                   COUNT(*) FILTER (WHERE ar.visibility = 'RESTRICTED') AS restricted_cnt,
                   AVG(CASE WHEN ar.status = 'PUBLISHED' THEN EXTRACT(EPOCH FROM (ar.updated_at - ar.created_at)) / 3600.0 END) AS avg_pub_hours
            FROM archive_records ar
            LEFT JOIN languages l ON l.id = ar.primary_language_id
            """ + where,
            params.toArray()
        );

        long totalCols = queryCount(
            "SELECT COUNT(*) FROM collections WHERE organization_id = ? AND status NOT IN ('DELETED', 'ARCHIVED')",
            f.organizationId()
        );

        long totalActive = toLong(counts.get("total_active"));
        long published = toLong(counts.get("published_cnt"));
        Double pubRate = calc.percentage(published, totalActive);

        // Previous period comparison over identical day span
        long spanDays = Math.max(1L, ChronoUnit.DAYS.between(f.from(), f.to()) + 1);
        Timestamp curStart = Timestamp.from(f.from().atStartOfDay().toInstant(ZoneOffset.UTC));
        Timestamp curEnd = Timestamp.from(f.to().plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC));
        Timestamp prevStart = Timestamp.from(f.from().minusDays(spanDays).atStartOfDay().toInstant(ZoneOffset.UTC));
        long curPeriodCreated = queryCount(
            "SELECT COUNT(*) FROM archive_records WHERE organization_id = ? AND created_at >= ? AND created_at < ?",
            f.organizationId(), curStart, curEnd
        );
        long prevPeriodCreated = queryCount(
            "SELECT COUNT(*) FROM archive_records WHERE organization_id = ? AND created_at >= ? AND created_at < ?",
            f.organizationId(), prevStart, curStart
        );

        List<DimensionCount> byCategory = jdbc.query(
            """
            SELECT ac.name AS label, COUNT(ar.id) AS cnt
            FROM archive_records ar
            JOIN archive_categories ac ON ac.id = ar.category_id
            LEFT JOIN languages l ON l.id = ar.primary_language_id
            """ + where + " GROUP BY ac.name ORDER BY cnt DESC",
            (rs, idx) -> new DimensionCount(rs.getString("label"), rs.getString("label"), rs.getLong("cnt"), false, null),
            params.toArray()
        );

        List<DimensionCount> byStatus = jdbc.query(
            "SELECT ar.status AS label, COUNT(ar.id) AS cnt FROM archive_records ar LEFT JOIN languages l ON l.id = ar.primary_language_id "
                + where + " GROUP BY ar.status ORDER BY cnt DESC",
            (rs, idx) -> new DimensionCount(rs.getString("label"), rs.getString("label"), rs.getLong("cnt"), false, null),
            params.toArray()
        );

        List<TimeSeriesPoint> createdOverTime = jdbc.query(
            """
            SELECT TO_CHAR(DATE_TRUNC('month', ar.created_at), 'YYYY-MM') AS month_key,
                   COUNT(*) AS created_cnt,
                   COUNT(*) FILTER (WHERE ar.status = 'PUBLISHED') AS pub_cnt
            FROM archive_records ar
            LEFT JOIN languages l ON l.id = ar.primary_language_id
            """ + where + " GROUP BY month_key ORDER BY month_key ASC",
            (rs, idx) -> new TimeSeriesPoint(rs.getString("month_key"), rs.getLong("created_cnt"), rs.getLong("pub_cnt")),
            params.toArray()
        );

        return new ArchiveAnalyticsMetrics(
            new AnalyticsPeriod(f.from(), f.to(), f.timezone()),
            Instant.now(),
            totalActive,
            published,
            toLong(counts.get("pending_cnt")),
            toLong(counts.get("approved_cnt")),
            toLong(counts.get("rejected_cnt")),
            toLong(counts.get("archived_cnt")),
            toLong(counts.get("public_cnt")),
            includeRestricted ? toLong(counts.get("restricted_cnt")) : 0L,
            totalCols,
            pubRate,
            toNullableDouble(counts.get("avg_pub_hours")),
            calc.growthPercentage(curPeriodCreated, prevPeriodCreated),
            byCategory,
            byStatus,
            createdOverTime
        );
    }

    @Override
    public MediaAnalyticsMetrics queryMediaAnalytics(AnalyticsFilter f) {
        long totalAssets = queryCount(
            "SELECT COUNT(*) FROM media_assets WHERE organization_id = ? AND status <> 'DELETED'",
            f.organizationId()
        );
        Map<String, Object> jobCounts = jdbc.queryForMap(
            """
            SELECT COUNT(DISTINCT CASE WHEN status IN ('COMPLETED', 'APPROVED') THEN media_asset_id END) AS completed_cnt,
                   COUNT(DISTINCT CASE WHEN status = 'FAILED' THEN media_asset_id END) AS failed_cnt,
                   COUNT(*) FILTER (WHERE status IN ('QUEUED', 'RUNNING', 'RETRY_WAIT')) AS active_cnt,
                   COUNT(*) FILTER (WHERE attempt_count > 1) AS retried_cnt,
                   AVG(CASE WHEN started_at IS NOT NULL AND completed_at IS NOT NULL
                            THEN EXTRACT(EPOCH FROM (completed_at - started_at)) END) AS avg_sec,
                   COUNT(DISTINCT CASE WHEN processing_type LIKE '%OCR%' AND status IN ('COMPLETED', 'APPROVED') THEN media_asset_id END) AS ocr_cnt,
                   COUNT(DISTINCT CASE WHEN processing_type LIKE '%TRANSCR%' AND status IN ('COMPLETED', 'APPROVED') THEN media_asset_id END) AS trans_cnt
            FROM processing_jobs
            WHERE organization_id = ?
            """,
            f.organizationId()
        );
        Map<String, Object> resultCounts = jdbc.queryForMap(
            """
            SELECT COUNT(*) FILTER (WHERE pr.status = 'REVIEW_PENDING') AS pending_res,
                   COUNT(*) FILTER (WHERE pr.status = 'APPROVED') AS approved_res
            FROM processing_results pr
            JOIN processing_jobs pj ON pj.id = pr.job_id
            WHERE pj.organization_id = ?
            """,
            f.organizationId()
        );
        List<DimensionCount> byMediaType = jdbc.query(
            """
            SELECT media_type, COUNT(*) AS cnt
            FROM media_assets
            WHERE organization_id = ? AND status <> 'DELETED'
            GROUP BY media_type ORDER BY cnt DESC
            """,
            (rs, idx) -> new DimensionCount(rs.getString("media_type"), rs.getString("media_type"), rs.getLong("cnt"), false, null),
            f.organizationId()
        );

        long completed = toLong(jobCounts.get("completed_cnt"));
        long failed = toLong(jobCounts.get("failed_cnt"));
        return new MediaAnalyticsMetrics(
            new AnalyticsPeriod(f.from(), f.to(), f.timezone()),
            Instant.now(),
            totalAssets,
            completed,
            failed,
            toLong(jobCounts.get("active_cnt")),
            toLong(jobCounts.get("retried_cnt")),
            toLong(resultCounts.get("pending_res")),
            toLong(resultCounts.get("approved_res")),
            toLong(jobCounts.get("ocr_cnt")),
            toLong(jobCounts.get("trans_cnt")),
            calc.percentage(completed, completed + failed),
            toNullableDouble(jobCounts.get("avg_sec")),
            byMediaType
        );
    }

    @Override
    public GeographicCoverageMetrics queryGeographicCoverage(AnalyticsFilter f, int minGroupSize, boolean publicOnly) {
        String visCond = publicOnly
            ? " AND ar.visibility = 'PUBLIC' AND ar.status = 'PUBLISHED' AND COALESCE(gdp.visibility, 'RESTRICTED') IN ('PUBLIC_EXACT', 'PUBLIC_APPROXIMATE') "
            : "";

        Map<String, Object> stats = jdbc.queryForMap(
            """
            SELECT COUNT(DISTINCT gl.country_code) AS countries_cnt,
                   COUNT(DISTINCT COALESCE(aga.region_id::text, gl.administrative_level_1)) AS regions_cnt,
                   COUNT(*) FILTER (WHERE aga.precision IN ('EXACT_POINT', 'LOCALITY') AND COALESCE(gdp.visibility, 'RESTRICTED') NOT IN ('RESTRICTED', 'HIDDEN')) AS exact_cnt,
                   COUNT(*) FILTER (WHERE aga.precision IN ('APPROXIMATE_POINT', 'DISTRICT', 'STATE', 'REGION', 'COUNTRY', 'AREA') OR gdp.visibility = 'PUBLIC_APPROXIMATE') AS approx_cnt,
                   COUNT(*) FILTER (WHERE COALESCE(gdp.visibility, 'RESTRICTED') IN ('RESTRICTED', 'HIDDEN')) AS restricted_cnt
            FROM archive_geographic_associations aga
            JOIN archive_records ar ON ar.id = aga.archive_record_id
            JOIN geographic_locations gl ON gl.id = aga.location_id
            LEFT JOIN geographic_disclosure_policies gdp ON gdp.location_id = gl.id
            WHERE ar.organization_id = ?
            """ + visCond,
            f.organizationId()
        );

        long unknownLoc = queryCount(
            """
            SELECT COUNT(*) FROM archive_records ar
            WHERE ar.organization_id = ? AND ar.status <> 'REJECTED'
              AND NOT EXISTS (SELECT 1 FROM archive_geographic_associations aga WHERE aga.archive_record_id = ar.id)
            """,
            f.organizationId()
        );

        List<DimensionCount> byRegion = jdbc.query(
            """
            SELECT COALESCE(gl.administrative_level_1, gl.country_code, 'Unspecified Region') AS reg_name,
                   COUNT(DISTINCT ar.id) AS cnt
            FROM archive_geographic_associations aga
            JOIN archive_records ar ON ar.id = aga.archive_record_id
            JOIN geographic_locations gl ON gl.id = aga.location_id
            LEFT JOIN geographic_disclosure_policies gdp ON gdp.location_id = gl.id
            WHERE ar.organization_id = ?
              AND COALESCE(gdp.visibility, 'RESTRICTED') NOT IN ('RESTRICTED', 'HIDDEN')
            """ + visCond + " GROUP BY reg_name ORDER BY cnt DESC LIMIT 20",
            (rs, idx) -> new DimensionCount(rs.getString("reg_name"), rs.getString("reg_name"), rs.getLong("cnt"), false, "Documented archive coverage"),
            f.organizationId()
        );

        return new GeographicCoverageMetrics(
            new AnalyticsPeriod(f.from(), f.to(), f.timezone()),
            Instant.now(),
            "Counts represent documented archive coverage with privacy filtering; low counts do not indicate absence of cultural heritage.",
            toLong(stats.get("countries_cnt")),
            toLong(stats.get("regions_cnt")),
            toLong(stats.get("exact_cnt")),
            toLong(stats.get("approx_cnt")),
            unknownLoc,
            toLong(stats.get("restricted_cnt")),
            byRegion
        );
    }

    @Override
    public LanguageCoverageMetrics queryLanguageCoverage(AnalyticsFilter f, boolean publicOnly) {
        String visCond = publicOnly ? " AND ar.visibility = 'PUBLIC' AND ar.status = 'PUBLISHED' " : "";

        List<DimensionCount> byLanguage = jdbc.query(
            """
            SELECT l.code, l.name, COUNT(ar.id) AS cnt
            FROM archive_records ar
            JOIN languages l ON l.id = ar.primary_language_id
            WHERE ar.organization_id = ? AND ar.status <> 'REJECTED'
            """ + visCond + " GROUP BY l.code, l.name ORDER BY cnt DESC",
            (rs, idx) -> new DimensionCount(rs.getString("code"), rs.getString("name") + " (" + rs.getString("code") + ")", rs.getLong("cnt"), false, null),
            f.organizationId()
        );

        List<DimensionCount> byDialect = jdbc.query(
            """
            SELECT d.id::text AS did, d.name, COUNT(DISTINCT t.archive_record_id) AS cnt
            FROM dialects d
            JOIN transcriptions t ON t.dialect_id = d.id
            JOIN archive_records ar ON ar.id = t.archive_record_id
            WHERE ar.organization_id = ?
            """ + visCond + " GROUP BY d.id, d.name ORDER BY cnt DESC",
            (rs, idx) -> new DimensionCount(rs.getString("did"), rs.getString("name"), rs.getLong("cnt"), false, "Distinct dialect preserved"),
            f.organizationId()
        );

        Map<String, Object> txStats = jdbc.queryForMap(
            """
            SELECT COUNT(DISTINCT t.id) AS total_tx,
                   COUNT(DISTINCT CASE WHEN t.status IN ('APPROVED', 'HUMAN_VERIFIED', 'PUBLISHED') THEN t.id END) AS reviewed_tx,
                   COUNT(DISTINCT CASE WHEN t.source_type = 'MACHINE_GENERATED' AND t.status NOT IN ('APPROVED', 'HUMAN_VERIFIED', 'PUBLISHED') THEN t.id END) AS unreviewed_ai_tx,
                   COUNT(DISTINCT tr.id) AS approved_tr
            FROM transcriptions t
            JOIN archive_records ar ON ar.id = t.archive_record_id
            LEFT JOIN translations tr ON tr.source_transcription_id = t.id AND tr.status IN ('APPROVED', 'TRANSLATION_APPROVED', 'PUBLISHED')
            WHERE ar.organization_id = ?
            """ + visCond,
            f.organizationId()
        );

        long multilingualCollections = queryCount(
            """
            SELECT COUNT(*) FROM (
                SELECT ar.collection_id FROM archive_records ar
                WHERE ar.organization_id = ? AND ar.status <> 'REJECTED'
                GROUP BY ar.collection_id HAVING COUNT(DISTINCT ar.primary_language_id) > 1
            ) multi
            """,
            f.organizationId()
        );

        long totalTx = toLong(txStats.get("total_tx"));
        long approvedTr = toLong(txStats.get("approved_tr"));

        return new LanguageCoverageMetrics(
            new AnalyticsPeriod(f.from(), f.to(), f.timezone()),
            Instant.now(),
            byLanguage.size(),
            byDialect.size(),
            0L,
            multilingualCollections,
            totalTx,
            toLong(txStats.get("reviewed_tx")),
            toLong(txStats.get("unreviewed_ai_tx")),
            approvedTr,
            calc.percentage(approvedTr, totalTx),
            byLanguage,
            byDialect
        );
    }

    @Override
    public HistoricalCoverageMetrics queryHistoricalCoverage(AnalyticsFilter f, boolean publicOnly) {
        String visCond = publicOnly ? " AND ar.visibility = 'PUBLIC' AND ar.status = 'PUBLISHED' " : "";
        long withPeriod = queryCount(
            "SELECT COUNT(*) FROM archive_records ar WHERE ar.organization_id = ? AND ar.historical_period_id IS NOT NULL " + visCond,
            f.organizationId()
        );

        Map<String, Object> evStats = jdbc.queryForMap(
            """
            SELECT COUNT(*) FILTER (WHERE he.date_precision = 'EXACT') AS exact_cnt,
                   COUNT(*) FILTER (WHERE he.date_precision IN ('APPROXIMATE', 'BEFORE', 'AFTER', 'CENTURY', 'DECADE')) AS approx_cnt,
                   COUNT(*) FILTER (WHERE he.date_precision = 'RANGE') AS range_cnt,
                   COUNT(*) FILTER (WHERE he.date_precision = 'UNKNOWN') AS unknown_cnt,
                   COUNT(*) FILTER (WHERE ata.verification_status = 'CONFLICTING') AS conflict_cnt
            FROM archive_temporal_associations ata
            JOIN historical_events he ON he.id = ata.historical_event_id
            JOIN archive_records ar ON ar.id = ata.archive_record_id
            WHERE ar.organization_id = ?
            """ + visCond,
            f.organizationId()
        );

        List<DimensionCount> byPeriod = jdbc.query(
            """
            SELECT hp.name, COUNT(ar.id) AS cnt
            FROM archive_records ar
            JOIN historical_periods hp ON hp.id = ar.historical_period_id
            WHERE ar.organization_id = ?
            """ + visCond + " GROUP BY hp.name ORDER BY cnt DESC",
            (rs, idx) -> new DimensionCount(rs.getString("name"), rs.getString("name"), rs.getLong("cnt"), false, null),
            f.organizationId()
        );

        List<DimensionCount> byPrecision = jdbc.query(
            """
            SELECT he.date_precision AS prec, COUNT(ata.id) AS cnt
            FROM archive_temporal_associations ata
            JOIN historical_events he ON he.id = ata.historical_event_id
            JOIN archive_records ar ON ar.id = ata.archive_record_id
            WHERE ar.organization_id = ?
            """ + visCond + " GROUP BY he.date_precision ORDER BY cnt DESC",
            (rs, idx) -> new DimensionCount(rs.getString("prec"), rs.getString("prec"), rs.getLong("cnt"), false, "Original uncertainty preserved"),
            f.organizationId()
        );

        return new HistoricalCoverageMetrics(
            new AnalyticsPeriod(f.from(), f.to(), f.timezone()),
            Instant.now(),
            withPeriod,
            toLong(evStats.get("exact_cnt")),
            toLong(evStats.get("approx_cnt")),
            toLong(evStats.get("range_cnt")),
            toLong(evStats.get("unknown_cnt")),
            toLong(evStats.get("conflict_cnt")),
            byPeriod,
            byPrecision
        );
    }

    @Override
    public CommunityAnalyticsMetrics queryCommunityAnalytics(AnalyticsFilter f) {
        Map<String, Object> cStats = jdbc.queryForMap(
            """
            SELECT COUNT(DISTINCT contributor_id) AS active_contributors,
                   COUNT(*) FILTER (WHERE status <> 'DRAFT' AND status <> 'WITHDRAWN') AS submitted_cnt,
                   COUNT(*) FILTER (WHERE status = 'APPROVED') AS approved_cnt,
                   COUNT(*) FILTER (WHERE status = 'REJECTED') AS rejected_cnt,
                   COUNT(*) FILTER (WHERE status IN ('SUBMITTED', 'UNDER_REVIEW', 'NEEDS_CLARIFICATION')) AS pending_cnt,
                   AVG(CASE WHEN status IN ('APPROVED', 'REJECTED') AND submitted_at IS NOT NULL
                            THEN EXTRACT(EPOCH FROM (updated_at - submitted_at)) / 3600.0 END) AS avg_review_hrs
            FROM knowledge_contributions
            WHERE organization_id = ?
            """,
            f.organizationId()
        );

        long discussions = queryCount("SELECT COUNT(*) FROM community_discussions WHERE organization_id = ?", f.organizationId());
        long annotations = queryCount("SELECT COUNT(*) FROM community_annotations WHERE organization_id = ?", f.organizationId());
        long openReports = queryCount("SELECT COUNT(*) FROM community_reports WHERE organization_id = ? AND status IN ('OPEN', 'UNDER_REVIEW')", f.organizationId());
        long resolvedReports = queryCount("SELECT COUNT(*) FROM community_reports WHERE organization_id = ? AND status IN ('RESOLVED', 'DISMISSED')", f.organizationId());

        List<TimeSeriesPoint> trend = jdbc.query(
            """
            SELECT TO_CHAR(DATE_TRUNC('month', created_at), 'YYYY-MM') AS month_key,
                   COUNT(*) FILTER (WHERE status <> 'DRAFT') AS sub_cnt,
                   COUNT(*) FILTER (WHERE status = 'APPROVED') AS app_cnt
            FROM knowledge_contributions
            WHERE organization_id = ?
            GROUP BY month_key ORDER BY month_key ASC
            """,
            (rs, idx) -> new TimeSeriesPoint(rs.getString("month_key"), rs.getLong("sub_cnt"), rs.getLong("app_cnt")),
            f.organizationId()
        );

        long approved = toLong(cStats.get("approved_cnt"));
        long rejected = toLong(cStats.get("rejected_cnt"));
        return new CommunityAnalyticsMetrics(
            new AnalyticsPeriod(f.from(), f.to(), f.timezone()),
            Instant.now(),
            toLong(cStats.get("active_contributors")),
            0L,
            toLong(cStats.get("submitted_cnt")),
            approved,
            rejected,
            toLong(cStats.get("pending_cnt")),
            discussions,
            annotations,
            openReports,
            resolvedReports,
            calc.percentage(approved, approved + rejected),
            toNullableDouble(cStats.get("avg_review_hrs")),
            trend
        );
    }

    @Override
    public DiscoveryAnalyticsMetrics queryDiscoveryAnalytics(AnalyticsFilter f) {
        Map<String, Object> searchStats = jdbc.queryForMap(
            """
            SELECT COUNT(*) FILTER (WHERE search_mode = 'KEYWORD') AS kw_cnt,
                   COUNT(*) FILTER (WHERE search_mode = 'SEMANTIC') AS sem_cnt,
                   COUNT(*) FILTER (WHERE search_mode = 'HYBRID') AS hyb_cnt,
                   COUNT(*) FILTER (WHERE result_count = 0) AS zero_cnt,
                   AVG(latency_ms) AS avg_lat
            FROM search_query_audit_logs
            WHERE organization_id = ? OR organization_id IS NULL
            """,
            f.organizationId()
        );
        Map<String, Object> aiStats = jdbc.queryForMap(
            """
            SELECT COUNT(*) AS ai_total,
                   COUNT(*) FILTER (WHERE age.status = 'COMPLETED') AS ai_ok,
                   AVG(age.retrieval_duration_ms) AS avg_ret,
                   AVG(age.generation_duration_ms) AS avg_gen
            FROM ai_generation_events age
            WHERE age.organization_id = ?
            """,
            f.organizationId()
        );
        Map<String, Object> msgStats = jdbc.queryForMap(
            """
            SELECT COUNT(*) FILTER (WHERE am.answer_status = 'INSUFFICIENT_EVIDENCE') AS abstained,
                   COUNT(DISTINCT CASE WHEN ac.id IS NOT NULL THEN am.id END) AS cited_msgs,
                   COUNT(ac.id) AS total_cites
            FROM ai_messages am
            JOIN ai_conversations conv ON conv.id = am.conversation_id
            LEFT JOIN ai_citations ac ON ac.message_id = am.id
            WHERE conv.organization_id = ? AND am.role = 'ASSISTANT'
            """,
            f.organizationId()
        );
        Map<String, Object> fbStats = jdbc.queryForMap(
            """
            SELECT COUNT(*) FILTER (WHERE af.rating = 'HELPFUL') AS helpful_cnt,
                   COUNT(*) FILTER (WHERE af.rating = 'NOT_HELPFUL') AS bad_cnt
            FROM ai_feedback af
            JOIN ai_messages am ON am.id = af.message_id
            JOIN ai_conversations conv ON conv.id = am.conversation_id
            WHERE conv.organization_id = ?
            """,
            f.organizationId()
        );

        List<Map<String, Object>> evals = jdbc.queryForList(
            "SELECT precision_at_k, recall_at_k, mrr FROM search_quality_evaluations ORDER BY created_at DESC LIMIT 1"
        );
        Double pAtK = evals.isEmpty() ? null : toNullableDouble(evals.get(0).get("precision_at_k"));
        Double rAtK = evals.isEmpty() ? null : toNullableDouble(evals.get(0).get("recall_at_k"));
        Double mrr = evals.isEmpty() ? null : toNullableDouble(evals.get(0).get("mrr"));

        long aiTotal = toLong(aiStats.get("ai_total"));
        long cited = toLong(msgStats.get("cited_msgs"));
        long totalCites = toLong(msgStats.get("total_cites"));
        long abstained = toLong(msgStats.get("abstained"));

        return new DiscoveryAnalyticsMetrics(
            new AnalyticsPeriod(f.from(), f.to(), f.timezone()),
            Instant.now(),
            toLong(searchStats.get("kw_cnt")),
            toLong(searchStats.get("sem_cnt")),
            toLong(searchStats.get("hyb_cnt")),
            toLong(searchStats.get("zero_cnt")),
            aiTotal,
            toLong(aiStats.get("ai_ok")),
            abstained,
            cited,
            totalCites,
            totalCites,
            toLong(fbStats.get("helpful_cnt")),
            toLong(fbStats.get("bad_cnt")),
            calc.percentage(cited, aiTotal),
            calc.percentage(totalCites, totalCites),
            calc.percentage(abstained, aiTotal),
            toNullableDouble(aiStats.get("avg_ret")),
            toNullableDouble(aiStats.get("avg_gen")),
            pAtK,
            rAtK,
            mrr
        );
    }

    @Override
    public ResearchEngagementMetrics queryResearchEngagement(AnalyticsFilter f) {
        Map<String, Object> ev = jdbc.queryForMap(
            """
            SELECT COUNT(*) FILTER (WHERE event_type = 'ARCHIVE_RECORD_VIEWED') AS views,
                   COUNT(DISTINCT CASE WHEN event_type = 'ARCHIVE_RECORD_VIEWED' THEN archive_record_id END) AS distinct_recs,
                   COUNT(*) FILTER (WHERE event_type = 'SOURCE_OPENED') AS sources_opened,
                   COUNT(*) FILTER (WHERE event_type = 'SEARCH_PERFORMED') AS search_leads,
                   COUNT(DISTINCT session_id) AS sessions
            FROM analytics_events
            WHERE organization_id = ?
            """,
            f.organizationId()
        );
        return new ResearchEngagementMetrics(
            new AnalyticsPeriod(f.from(), f.to(), f.timezone()),
            Instant.now(),
            toLong(ev.get("views")),
            toLong(ev.get("distinct_recs")),
            toLong(ev.get("sources_opened")),
            0L,
            toLong(ev.get("search_leads")),
            toLong(ev.get("sessions")),
            0L
        );
    }

    @Override
    public PlatformOverviewMetrics queryPlatformOverview(LocalDate from, LocalDate to) {
        return new PlatformOverviewMetrics(
            new AnalyticsPeriod(from, to, "UTC"),
            Instant.now(),
            queryCount("SELECT COUNT(*) FROM organizations"),
            queryCount("SELECT COUNT(*) FROM organizations WHERE status = 'ACTIVE'"),
            queryCount("SELECT COUNT(*) FROM archive_records WHERE status <> 'REJECTED'"),
            queryCount("SELECT COUNT(*) FROM archive_records WHERE status = 'PUBLISHED'"),
            queryCount("SELECT COUNT(*) FROM media_assets WHERE status <> 'DELETED'"),
            queryCount("SELECT COUNT(*) FROM processing_jobs WHERE status = 'FAILED'"),
            queryCount("SELECT COUNT(*) FROM search_query_audit_logs"),
            queryCount("SELECT COUNT(*) FROM ai_generation_events"),
            queryCount("SELECT COUNT(*) FROM ai_generation_events WHERE status = 'FAILED'"),
            queryCount("SELECT COUNT(*) FROM knowledge_contributions WHERE status <> 'DRAFT'"),
            queryCount("SELECT COALESCE(SUM(file_size_bytes), 0) FROM media_assets WHERE status <> 'DELETED'"),
            queryCount("SELECT COUNT(DISTINCT primary_language_id) FROM archive_records WHERE status <> 'REJECTED'"),
            queryCount("SELECT COUNT(DISTINCT location_id) FROM archive_geographic_associations")
        );
    }

    @Override
    public PublicOverviewMetrics queryPublicOverview(LocalDate from, LocalDate to, int minGroupSize) {
        long pubRecords = queryCount("SELECT COUNT(*) FROM archive_records WHERE visibility = 'PUBLIC' AND status = 'PUBLISHED'");
        long pubCols = queryCount("SELECT COUNT(*) FROM collections WHERE visibility = 'PUBLIC' AND status = 'ACTIVE'");
        List<DimensionCount> byCategory = jdbc.query(
            """
            SELECT ac.name AS label, COUNT(ar.id) AS cnt
            FROM archive_records ar
            JOIN archive_categories ac ON ac.id = ar.category_id
            WHERE ar.visibility = 'PUBLIC' AND ar.status = 'PUBLISHED'
            GROUP BY ac.name ORDER BY cnt DESC
            """,
            (rs, idx) -> new DimensionCount(rs.getString("label"), rs.getString("label"), rs.getLong("cnt"), false, null)
        );
        List<DimensionCount> byLanguage = jdbc.query(
            """
            SELECT l.code, l.name, COUNT(ar.id) AS cnt
            FROM archive_records ar
            JOIN languages l ON l.id = ar.primary_language_id
            WHERE ar.visibility = 'PUBLIC' AND ar.status = 'PUBLISHED'
            GROUP BY l.code, l.name ORDER BY cnt DESC
            """,
            (rs, idx) -> new DimensionCount(rs.getString("code"), rs.getString("name"), rs.getLong("cnt"), false, null)
        );
        List<DimensionCount> byRegion = jdbc.query(
            """
            SELECT COALESCE(gl.administrative_level_1, gl.country_code, 'Unspecified') AS reg, COUNT(DISTINCT ar.id) AS cnt
            FROM archive_geographic_associations aga
            JOIN archive_records ar ON ar.id = aga.archive_record_id
            JOIN geographic_locations gl ON gl.id = aga.location_id
            LEFT JOIN geographic_disclosure_policies gdp ON gdp.location_id = gl.id
            WHERE ar.visibility = 'PUBLIC' AND ar.status = 'PUBLISHED'
              AND COALESCE(gdp.visibility, 'RESTRICTED') IN ('PUBLIC_EXACT', 'PUBLIC_APPROXIMATE')
            GROUP BY reg ORDER BY cnt DESC LIMIT 20
            """,
            (rs, idx) -> new DimensionCount(rs.getString("reg"), rs.getString("reg"), rs.getLong("cnt"), false, null)
        );
        List<DimensionCount> byPeriod = jdbc.query(
            """
            SELECT hp.name, COUNT(ar.id) AS cnt
            FROM archive_records ar
            JOIN historical_periods hp ON hp.id = ar.historical_period_id
            WHERE ar.visibility = 'PUBLIC' AND ar.status = 'PUBLISHED'
            GROUP BY hp.name ORDER BY cnt DESC
            """,
            (rs, idx) -> new DimensionCount(rs.getString("name"), rs.getString("name"), rs.getLong("cnt"), false, null)
        );

        return new PublicOverviewMetrics(
            new AnalyticsPeriod(from, to, "UTC"),
            Instant.now(),
            pubRecords,
            pubCols,
            byLanguage.size(),
            byRegion.size(),
            byCategory,
            byLanguage,
            byRegion,
            byPeriod
        );
    }

    @Override
    public ContributorPersonalMetrics queryContributorPersonalMetrics(UUID userId, LocalDate from, LocalDate to) {
        Map<String, Object> c = jdbc.queryForMap(
            """
            SELECT COUNT(*) FILTER (WHERE status <> 'DRAFT' AND status <> 'WITHDRAWN') AS sub_cnt,
                   COUNT(*) FILTER (WHERE status = 'APPROVED') AS app_cnt,
                   COUNT(*) FILTER (WHERE status IN ('SUBMITTED', 'UNDER_REVIEW', 'NEEDS_CLARIFICATION')) AS pend_cnt,
                   COUNT(*) FILTER (WHERE status = 'REJECTED') AS rej_cnt
            FROM knowledge_contributions WHERE contributor_id = ?
            """,
            userId
        );
        long discussions = queryCount("SELECT COUNT(*) FROM community_discussions WHERE created_by = ?", userId)
            + queryCount("SELECT COUNT(*) FROM community_comments WHERE created_by = ? AND status <> 'DELETED'", userId);
        long annotations = queryCount("SELECT COUNT(*) FROM community_annotations WHERE created_by = ? AND status <> 'REMOVED'", userId);

        return new ContributorPersonalMetrics(
            userId,
            new AnalyticsPeriod(from, to, "UTC"),
            Instant.now(),
            toLong(c.get("sub_cnt")),
            toLong(c.get("app_cnt")),
            toLong(c.get("pend_cnt")),
            toLong(c.get("rej_cnt")),
            discussions,
            annotations
        );
    }

    @Override
    public List<UUID> listActiveOrganizationIds() {
        return jdbc.queryForList("SELECT id FROM organizations WHERE status = 'ACTIVE'", UUID.class);
    }

    @Override
    public ReportJob saveReportJob(ReportJob job) {
        UUID id = job.id() != null ? job.id() : UUID.randomUUID();
        jdbc.update(
            """
            INSERT INTO analytics_report_jobs (
                id, organization_id, requester_id, scope_type, template_code, format,
                status, filter_state, row_count, error_message, completed_at, expires_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                status = EXCLUDED.status,
                row_count = EXCLUDED.row_count,
                error_message = EXCLUDED.error_message,
                completed_at = EXCLUDED.completed_at,
                expires_at = EXCLUDED.expires_at
            """,
            id, job.organizationId(), job.requesterId(), job.scopeType().name(), job.template().name(),
            job.format().name(), job.status().name(), toJson(job.filterState()), job.rowCount(),
            job.errorMessage(), toTimestamp(job.completedAt()), toTimestamp(job.expiresAt())
        );
        return findReportJobById(id).orElse(job);
    }

    @Override
    public Optional<ReportJob> findReportJobById(UUID reportJobId) {
        return jdbc.query(
            """
            SELECT id, organization_id, requester_id, scope_type, template_code, format,
                   status, filter_state::text, row_count, error_message, created_at, completed_at, expires_at
            FROM analytics_report_jobs WHERE id = ?
            """,
            (rs, idx) -> new ReportJob(
                UUID.fromString(rs.getString("id")),
                toUuid(rs.getString("organization_id")),
                UUID.fromString(rs.getString("requester_id")),
                AnalyticsScope.valueOf(rs.getString("scope_type")),
                ReportTemplate.valueOf(rs.getString("template_code")),
                ReportFormat.valueOf(rs.getString("format")),
                ReportJobStatus.valueOf(rs.getString("status")),
                parseMap(rs.getString("filter_state")),
                rs.getInt("row_count"),
                rs.getString("error_message"),
                toInstant(rs.getTimestamp("created_at")),
                toInstant(rs.getTimestamp("completed_at")),
                toInstant(rs.getTimestamp("expires_at"))
            ),
            reportJobId
        ).stream().findFirst();
    }

    @Override
    public List<ReportJob> listAuthorizedReportJobs(UUID userId, UUID organizationId, boolean platformAdmin, int limit) {
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
            SELECT id, organization_id, requester_id, scope_type, template_code, format,
                   status, filter_state::text, row_count, error_message, created_at, completed_at, expires_at
            FROM analytics_report_jobs WHERE 1=1
            """);
        if (organizationId != null) {
            sql.append(" AND organization_id = ?");
            params.add(organizationId);
        } else if (!platformAdmin) {
            sql.append(" AND requester_id = ?");
            params.add(userId);
        }
        sql.append(" ORDER BY created_at DESC LIMIT ?");
        params.add(limit);

        return jdbc.query(sql.toString(), (rs, idx) -> new ReportJob(
            UUID.fromString(rs.getString("id")),
            toUuid(rs.getString("organization_id")),
            UUID.fromString(rs.getString("requester_id")),
            AnalyticsScope.valueOf(rs.getString("scope_type")),
            ReportTemplate.valueOf(rs.getString("template_code")),
            ReportFormat.valueOf(rs.getString("format")),
            ReportJobStatus.valueOf(rs.getString("status")),
            parseMap(rs.getString("filter_state")),
            rs.getInt("row_count"),
            rs.getString("error_message"),
            toInstant(rs.getTimestamp("created_at")),
            toInstant(rs.getTimestamp("completed_at")),
            toInstant(rs.getTimestamp("expires_at"))
        ), params.toArray());
    }

    @Override
    public int expireOldReportJobs(Instant now) {
        return jdbc.update(
            "UPDATE analytics_report_jobs SET status = 'EXPIRED' WHERE status = 'COMPLETED' AND expires_at <= ?",
            Timestamp.from(now)
        );
    }

    @Override
    public void recordExportAudit(UUID reportJobId, UUID organizationId, UUID actorId, String action, String filterJson) {
        jdbc.update(
            """
            INSERT INTO analytics_export_audit (id, report_job_id, organization_id, actor_user_id, action, filter_state)
            VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb))
            """,
            UUID.randomUUID(), reportJobId, organizationId, actorId, action,
            filterJson != null && filterJson.startsWith("{") ? filterJson : "{}"
        );
    }

    private void appendArchiveFilters(StringBuilder where, List<Object> params, AnalyticsFilter f, boolean includeRestricted) {
        if (!includeRestricted) {
            where.append(" AND ar.visibility = 'PUBLIC' AND ar.status = 'PUBLISHED' ");
        }
        if (f.collectionId() != null) {
            where.append(" AND ar.collection_id = ?");
            params.add(f.collectionId());
        }
        if (f.categoryId() != null) {
            where.append(" AND ar.category_id = ?");
            params.add(f.categoryId());
        }
        if (f.languageCode() != null && !f.languageCode().isBlank()) {
            where.append(" AND l.code = ?");
            params.add(f.languageCode());
        }
        if (f.historicalPeriodId() != null) {
            where.append(" AND ar.historical_period_id = ?");
            params.add(f.historicalPeriodId());
        }
        if (f.publicationStatus() != null && !f.publicationStatus().isBlank()) {
            where.append(" AND ar.status = ?");
            params.add(f.publicationStatus());
        }
    }

    private long queryCount(String sql, Object... params) {
        Long val = jdbc.queryForObject(sql, Long.class, params);
        return val != null ? val : 0L;
    }

    private long toLong(Object val) {
        return val instanceof Number n ? n.longValue() : 0L;
    }

    private Double toNullableDouble(Object val) {
        if (val instanceof Number n) {
            return Math.round(n.doubleValue() * 100.0) / 100.0;
        }
        return null;
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj != null ? obj : Map.of());
        } catch (Exception ex) {
            return "{}";
        }
    }

    private Map<String, Object> parseMap(String raw) {
        if (raw == null || raw.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {});
        } catch (Exception ex) {
            return Map.of();
        }
    }

    private UUID toUuid(String raw) {
        return raw != null && !raw.isBlank() ? UUID.fromString(raw) : null;
    }

    private Instant toInstant(Timestamp ts) {
        return ts != null ? ts.toInstant() : null;
    }

    private Timestamp toTimestamp(Instant i) {
        return i != null ? Timestamp.from(i) : null;
    }
}
