package com.echoarchive.analytics.api;

import com.echoarchive.analytics.api.dto.AnalyticsDtos.IngestAnalyticsEventRequest;
import com.echoarchive.analytics.domain.port.AnalyticsAuthorizationPort;
import com.echoarchive.analytics.domain.service.AnalyticsEventService;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/analytics/events")
public class AnalyticsEventController {

    private final AnalyticsEventService eventService;
    private final AnalyticsAuthorizationPort authorizationPort;

    public AnalyticsEventController(
        AnalyticsEventService eventService,
        AnalyticsAuthorizationPort authorizationPort
    ) {
        this.eventService = eventService;
        this.authorizationPort = authorizationPort;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> ingestEvent(
        @CurrentUser UUID userId,
        @Valid @RequestBody IngestAnalyticsEventRequest req
    ) {
        authorizationPort.assertUserActive(userId);
        boolean inserted = eventService.ingestEvent(
            req.eventId(), req.eventType(), req.organizationId(), req.archiveRecordId(),
            userId, req.sessionId(), req.source(), req.occurredAt(), req.metadata()
        );
        return ResponseEntity.ok(Map.of("accepted", true, "deduplicated", !inserted));
    }
}
