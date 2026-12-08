package com.echoarchive.analytics.api;

import com.echoarchive.analytics.domain.model.AnalyticsModels.*;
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
@RequestMapping("/api/v1/analytics")
public class OrganizationAnalyticsController {

    private final AnalyticsQueryService queryService;
    private final AnalyticsAuthorizationPort authorizationPort;

    public OrganizationAnalyticsController(
        AnalyticsQueryService queryService,
        AnalyticsAuthorizationPort authorizationPort
    ) {
        this.queryService = queryService;
        this.authorizationPort = authorizationPort;
    }

    @GetMapping("/organization/overview")
    public ResponseEntity<OrganizationOverviewMetrics> getOverview(
        @CurrentUser UUID userId, Authentication auth,
        @RequestParam UUID organizationId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) UUID collectionId,
        @RequestParam(required = false) UUID categoryId,
        @RequestParam(required = false) String languageCode,
        @RequestParam(required = false) UUID regionId,
        @RequestParam(required = false) UUID historicalPeriodId,
        @RequestParam(required = false) String publicationStatus,
        @RequestParam(required = false) String timezone
    ) {
        return ResponseEntity.ok(queryService.getOrganizationOverview(
            userId, authorizationPort.isPlatformAdmin(auth),
            new AnalyticsFilter(organizationId, from, to, collectionId, categoryId, languageCode, regionId, historicalPeriodId, publicationStatus, timezone)
        ));
    }

    @GetMapping("/organization/archive")
    public ResponseEntity<ArchiveAnalyticsMetrics> getArchive(
        @CurrentUser UUID userId, Authentication auth,
        @RequestParam UUID organizationId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) UUID collectionId,
        @RequestParam(required = false) UUID categoryId,
        @RequestParam(required = false) String languageCode,
        @RequestParam(required = false) UUID historicalPeriodId,
        @RequestParam(required = false) String publicationStatus,
        @RequestParam(required = false) String timezone
    ) {
        return ResponseEntity.ok(queryService.getOrganizationArchive(
            userId, authorizationPort.isPlatformAdmin(auth),
            new AnalyticsFilter(organizationId, from, to, collectionId, categoryId, languageCode, null, historicalPeriodId, publicationStatus, timezone)
        ));
    }

    @GetMapping("/organization/media")
    public ResponseEntity<MediaAnalyticsMetrics> getMedia(
        @CurrentUser UUID userId, Authentication auth,
        @RequestParam UUID organizationId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) String timezone
    ) {
        return ResponseEntity.ok(queryService.getOrganizationMedia(
            userId, authorizationPort.isPlatformAdmin(auth),
            new AnalyticsFilter(organizationId, from, to, null, null, null, null, null, null, timezone)
        ));
    }

    @GetMapping("/organization/geography")
    public ResponseEntity<GeographicCoverageMetrics> getGeography(
        @CurrentUser UUID userId, Authentication auth,
        @RequestParam UUID organizationId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) String timezone
    ) {
        return ResponseEntity.ok(queryService.getOrganizationGeography(
            userId, authorizationPort.isPlatformAdmin(auth),
            new AnalyticsFilter(organizationId, from, to, null, null, null, null, null, null, timezone)
        ));
    }

    @GetMapping("/organization/languages")
    public ResponseEntity<LanguageCoverageMetrics> getLanguages(
        @CurrentUser UUID userId, Authentication auth,
        @RequestParam UUID organizationId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) String timezone
    ) {
        return ResponseEntity.ok(queryService.getOrganizationLanguages(
            userId, authorizationPort.isPlatformAdmin(auth),
            new AnalyticsFilter(organizationId, from, to, null, null, null, null, null, null, timezone)
        ));
    }

    @GetMapping("/organization/history")
    public ResponseEntity<HistoricalCoverageMetrics> getHistory(
        @CurrentUser UUID userId, Authentication auth,
        @RequestParam UUID organizationId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) String timezone
    ) {
        return ResponseEntity.ok(queryService.getOrganizationHistory(
            userId, authorizationPort.isPlatformAdmin(auth),
            new AnalyticsFilter(organizationId, from, to, null, null, null, null, null, null, timezone)
        ));
    }

    @GetMapping("/organization/community")
    public ResponseEntity<CommunityAnalyticsMetrics> getCommunity(
        @CurrentUser UUID userId, Authentication auth,
        @RequestParam UUID organizationId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) String timezone
    ) {
        return ResponseEntity.ok(queryService.getOrganizationCommunity(
            userId, authorizationPort.isPlatformAdmin(auth),
            new AnalyticsFilter(organizationId, from, to, null, null, null, null, null, null, timezone)
        ));
    }

    @GetMapping("/organization/discovery")
    public ResponseEntity<DiscoveryAnalyticsMetrics> getDiscovery(
        @CurrentUser UUID userId, Authentication auth,
        @RequestParam UUID organizationId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) String timezone
    ) {
        return ResponseEntity.ok(queryService.getOrganizationDiscovery(
            userId, authorizationPort.isPlatformAdmin(auth),
            new AnalyticsFilter(organizationId, from, to, null, null, null, null, null, null, timezone)
        ));
    }

    @GetMapping("/organization/research")
    public ResponseEntity<ResearchEngagementMetrics> getResearch(
        @CurrentUser UUID userId, Authentication auth,
        @RequestParam UUID organizationId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) String timezone
    ) {
        return ResponseEntity.ok(queryService.getOrganizationResearch(
            userId, authorizationPort.isPlatformAdmin(auth),
            new AnalyticsFilter(organizationId, from, to, null, null, null, null, null, null, timezone)
        ));
    }

    @GetMapping("/contributors/me")
    public ResponseEntity<ContributorPersonalMetrics> getMyContributorStats(
        @CurrentUser UUID userId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) String timezone
    ) {
        return ResponseEntity.ok(queryService.getMyContributorMetrics(userId, from, to, timezone));
    }

    @GetMapping("/metrics")
    public ResponseEntity<List<MetricDefinition>> listMetricDefinitions(@CurrentUser UUID userId) {
        return ResponseEntity.ok(queryService.listMetricDefinitions(userId));
    }
}
