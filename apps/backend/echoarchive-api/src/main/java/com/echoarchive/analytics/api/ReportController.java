package com.echoarchive.analytics.api;

import com.echoarchive.analytics.api.dto.AnalyticsDtos.CreateReportRequest;
import com.echoarchive.analytics.domain.model.AnalyticsModels.*;
import com.echoarchive.analytics.domain.port.AnalyticsAuthorizationPort;
import com.echoarchive.analytics.domain.service.ReportService;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/analytics/reports")
public class ReportController {

    private final ReportService reportService;
    private final AnalyticsAuthorizationPort authorizationPort;

    public ReportController(ReportService reportService, AnalyticsAuthorizationPort authorizationPort) {
        this.reportService = reportService;
        this.authorizationPort = authorizationPort;
    }

    @PostMapping
    public ResponseEntity<ReportJob> createReport(
        @CurrentUser UUID userId,
        Authentication auth,
        @Valid @RequestBody CreateReportRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        AnalyticsFilter filter = new AnalyticsFilter(
            req.organizationId(), req.from(), req.to(), req.collectionId(), req.categoryId(),
            req.languageCode(), req.regionId(), req.historicalPeriodId(), null, req.timezone()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(
            reportService.createAndGenerateReport(userId, admin, req.scope(), req.organizationId(), req.template(), req.format(), filter)
        );
    }

    @GetMapping
    public ResponseEntity<List<ReportJob>> listReports(
        @CurrentUser UUID userId,
        Authentication auth,
        @RequestParam(required = false) UUID organizationId,
        @RequestParam(defaultValue = "25") int limit
    ) {
        return ResponseEntity.ok(
            reportService.listAuthorizedReports(userId, organizationId, authorizationPort.isPlatformAdmin(auth), limit)
        );
    }

    @GetMapping("/templates")
    public ResponseEntity<List<ReportTemplateInfo>> listTemplates() {
        return ResponseEntity.ok(reportService.listTemplates());
    }

    @GetMapping("/{reportId}")
    public ResponseEntity<ReportJob> getReportStatus(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID reportId
    ) {
        return ResponseEntity.ok(
            reportService.getReportJob(userId, reportId, authorizationPort.isPlatformAdmin(auth))
        );
    }

    @GetMapping("/{reportId}/download")
    public ResponseEntity<byte[]> downloadReport(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID reportId
    ) {
        ReportFile file = reportService.downloadReport(userId, reportId, authorizationPort.isPlatformAdmin(auth));
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.filename() + "\"")
            .header("X-Report-Sha256", file.checksumSha256())
            .contentType(MediaType.parseMediaType(file.contentType()))
            .contentLength(file.byteSize())
            .body(file.payloadBytes());
    }

    @DeleteMapping("/{reportId}")
    public ResponseEntity<Void> deleteReport(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID reportId
    ) {
        reportService.deleteReport(userId, reportId, authorizationPort.isPlatformAdmin(auth));
        return ResponseEntity.noContent().build();
    }
}
