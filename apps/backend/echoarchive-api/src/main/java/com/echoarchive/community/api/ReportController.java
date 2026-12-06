package com.echoarchive.community.api;

import com.echoarchive.community.api.dto.ContributionAndAnnotationDtos.CreateReportRequest;
import com.echoarchive.community.api.dto.ContributionAndAnnotationDtos.ModerationActionRequest;
import com.echoarchive.community.domain.model.*;
import com.echoarchive.community.domain.port.CommunityAuthorizationPort;
import com.echoarchive.community.domain.service.ModerationService;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
public class ReportController {

    private final ModerationService moderationService;
    private final CommunityAuthorizationPort authorizationPort;

    public ReportController(ModerationService moderationService, CommunityAuthorizationPort authorizationPort) {
        this.moderationService = moderationService;
        this.authorizationPort = authorizationPort;
    }

    @PostMapping("/api/v1/community/reports")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ReportSummaryResponse> submitReport(
        @CurrentUser UUID reporterId,
        @Valid @RequestBody CreateReportRequest req
    ) {
        ModerationReport r = moderationService.submitReport(
            reporterId, req.organizationId(), req.targetType(), req.targetId(), req.reason(), req.description()
        );
        return ResponseEntity.ok(ReportSummaryResponse.from(r));
    }

    @GetMapping("/api/v1/admin/community/reports")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<ReportSummaryResponse>> listModerationQueue(
        @CurrentUser UUID moderatorId,
        Authentication authentication,
        @RequestParam(required = false) UUID organizationId,
        @RequestParam(required = false) ReportStatus status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(moderationService.listReports(
            organizationId, moderatorId, authorizationPort.isPlatformAdmin(authentication), status, page, size
        ).stream().map(ReportSummaryResponse::from).toList());
    }

    @PostMapping("/api/v1/admin/community/reports/{id}/actions")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModerationAction> executeModerationAction(
        @PathVariable UUID id,
        @CurrentUser UUID moderatorId,
        Authentication authentication,
        @Valid @RequestBody ModerationActionRequest req
    ) {
        return ResponseEntity.ok(moderationService.executeAction(
            id, moderatorId, authorizationPort.isPlatformAdmin(authentication), req.action(), req.rationale()
        ));
    }

    /**
     * Intentionally omits reporterId to preserve private reporter confidentiality.
     */
    public record ReportSummaryResponse(
        UUID id,
        UUID organizationId,
        ReportTargetType targetType,
        UUID targetId,
        ReportReason reason,
        String description,
        ReportStatus status,
        UUID assignedModeratorId,
        Instant createdAt,
        Instant resolvedAt
    ) {
        public static ReportSummaryResponse from(ModerationReport r) {
            return new ReportSummaryResponse(
                r.id(), r.organizationId(), r.targetType(), r.targetId(),
                r.reason(), r.description(), r.status(), r.assignedModeratorId(),
                r.createdAt(), r.resolvedAt()
            );
        }
    }
}
