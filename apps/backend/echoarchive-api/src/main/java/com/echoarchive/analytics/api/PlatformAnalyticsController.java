package com.echoarchive.analytics.api;

import com.echoarchive.analytics.api.dto.AnalyticsDtos.TriggerAggregationRequest;
import com.echoarchive.analytics.domain.model.AnalyticsModels.AggregationJob;
import com.echoarchive.analytics.domain.model.AnalyticsModels.PlatformOverviewMetrics;
import com.echoarchive.analytics.domain.port.AnalyticsAuthorizationPort;
import com.echoarchive.analytics.domain.service.AnalyticsAggregationService;
import com.echoarchive.analytics.domain.service.AnalyticsQueryService;
import com.echoarchive.shared.security.CurrentUser;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/analytics")
public class PlatformAnalyticsController {

    private final AnalyticsQueryService queryService;
    private final AnalyticsAggregationService aggregationService;
    private final AnalyticsAuthorizationPort authorizationPort;

    public PlatformAnalyticsController(
        AnalyticsQueryService queryService,
        AnalyticsAggregationService aggregationService,
        AnalyticsAuthorizationPort authorizationPort
    ) {
        this.queryService = queryService;
        this.aggregationService = aggregationService;
        this.authorizationPort = authorizationPort;
    }

    @GetMapping("/platform/overview")
    public ResponseEntity<PlatformOverviewMetrics> getPlatformOverview(
        @CurrentUser UUID userId,
        Authentication auth,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) String timezone
    ) {
        return ResponseEntity.ok(queryService.getPlatformOverview(userId, authorizationPort.isPlatformAdmin(auth), from, to, timezone));
    }

    @PostMapping("/admin/aggregations/run")
    public ResponseEntity<AggregationJob> runAggregation(
        @CurrentUser UUID userId,
        Authentication auth,
        @RequestBody(required = false) TriggerAggregationRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(aggregationService.runAggregation(
            req != null ? req.periodType() : null,
            req != null ? req.periodStart() : null,
            req != null ? req.periodEnd() : null,
            userId,
            admin
        ));
    }

    @GetMapping("/admin/aggregations")
    public ResponseEntity<List<AggregationJob>> listAggregationJobs(
        Authentication auth,
        @RequestParam(defaultValue = "20") int limit
    ) {
        return ResponseEntity.ok(aggregationService.listJobs(authorizationPort.isPlatformAdmin(auth), limit));
    }

    @GetMapping("/admin/aggregations/{jobId}")
    public ResponseEntity<AggregationJob> getAggregationJob(
        Authentication auth,
        @PathVariable UUID jobId
    ) {
        return ResponseEntity.ok(aggregationService.getJob(jobId, authorizationPort.isPlatformAdmin(auth)));
    }

    @PostMapping("/admin/aggregations/{jobId}/retry")
    public ResponseEntity<AggregationJob> retryAggregationJob(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID jobId
    ) {
        return ResponseEntity.ok(aggregationService.retryJob(jobId, userId, authorizationPort.isPlatformAdmin(auth)));
    }
}
