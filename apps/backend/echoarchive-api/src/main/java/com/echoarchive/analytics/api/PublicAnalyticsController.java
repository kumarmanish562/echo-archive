package com.echoarchive.analytics.api;

import com.echoarchive.analytics.domain.model.AnalyticsModels.DimensionCount;
import com.echoarchive.analytics.domain.model.AnalyticsModels.PublicOverviewMetrics;
import com.echoarchive.analytics.domain.port.AnalyticsAuthorizationPort;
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
@RequestMapping("/api/v1/analytics/public")
public class PublicAnalyticsController {

    private final AnalyticsQueryService queryService;
    private final AnalyticsAuthorizationPort authorizationPort;

    public PublicAnalyticsController(
        AnalyticsQueryService queryService,
        AnalyticsAuthorizationPort authorizationPort
    ) {
        this.queryService = queryService;
        this.authorizationPort = authorizationPort;
    }

    @GetMapping("/overview")
    public ResponseEntity<PublicOverviewMetrics> getOverview(
        @CurrentUser UUID userId, Authentication auth,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) String timezone
    ) {
        return ResponseEntity.ok(queryService.getPublicOverview(userId, authorizationPort.isPlatformAdmin(auth), from, to, timezone));
    }

    @GetMapping("/geography")
    public ResponseEntity<List<DimensionCount>> getGeography(
        @CurrentUser UUID userId, Authentication auth,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) String timezone
    ) {
        return ResponseEntity.ok(queryService.getPublicOverview(userId, authorizationPort.isPlatformAdmin(auth), from, to, timezone).byRegion());
    }

    @GetMapping("/languages")
    public ResponseEntity<List<DimensionCount>> getLanguages(
        @CurrentUser UUID userId, Authentication auth,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) String timezone
    ) {
        return ResponseEntity.ok(queryService.getPublicOverview(userId, authorizationPort.isPlatformAdmin(auth), from, to, timezone).byLanguage());
    }

    @GetMapping("/history")
    public ResponseEntity<List<DimensionCount>> getHistory(
        @CurrentUser UUID userId, Authentication auth,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) String timezone
    ) {
        return ResponseEntity.ok(queryService.getPublicOverview(userId, authorizationPort.isPlatformAdmin(auth), from, to, timezone).byPeriod());
    }
}
