package com.echoarchive.discovery.api;

import com.echoarchive.discovery.api.dto.DiscoveryDtos.CreateTimelineEventRequest;
import com.echoarchive.discovery.domain.model.DiscoveryEnums.DatePrecision;
import com.echoarchive.discovery.domain.model.DiscoveryEnums.DateType;
import com.echoarchive.discovery.domain.model.TimelineAndRelationshipModels.*;
import com.echoarchive.discovery.domain.port.DiscoveryAuthorizationPort;
import com.echoarchive.discovery.domain.service.TimelineDiscoveryService;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/discovery/timeline")
public class TimelineDiscoveryController {

    private final TimelineDiscoveryService timelineService;
    private final DiscoveryAuthorizationPort authorizationPort;

    public TimelineDiscoveryController(
        TimelineDiscoveryService timelineService,
        DiscoveryAuthorizationPort authorizationPort
    ) {
        this.timelineService = timelineService;
        this.authorizationPort = authorizationPort;
    }

    @GetMapping
    public ResponseEntity<List<TimelineEntry>> queryTimeline(
        @CurrentUser UUID userId,
        Authentication auth,
        @RequestParam(required = false) Integer fromYear,
        @RequestParam(required = false) Integer toYear,
        @RequestParam(required = false) List<DateType> dateTypes,
        @RequestParam(required = false) List<DatePrecision> datePrecisions,
        @RequestParam(required = false) UUID regionId,
        @RequestParam(required = false) List<UUID> categoryIds,
        @RequestParam(required = false) List<String> languageCodes,
        @RequestParam(required = false) List<UUID> historicalPeriodIds,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "50") int size
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(timelineService.queryTimeline(
            userId, admin, fromYear, toYear, dateTypes, datePrecisions,
            regionId, categoryIds, languageCodes, historicalPeriodIds, null, null, page, size
        ));
    }

    @GetMapping("/periods")
    public ResponseEntity<List<HistoricalPeriodSummary>> getPeriods(
        @CurrentUser UUID userId,
        Authentication auth
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(timelineService.listHistoricalPeriods(userId, admin));
    }

    @GetMapping("/summary")
    public ResponseEntity<List<HistoricalPeriodSummary>> getSummary(
        @CurrentUser UUID userId,
        Authentication auth
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(timelineService.listHistoricalPeriods(userId, admin));
    }

    @GetMapping("/records/{recordId}")
    public ResponseEntity<List<TimelineEntry>> getRecordTimeline(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID recordId
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(timelineService.queryTimeline(
            userId, admin, null, null, null, null, null, null, null, null, recordId, null, 0, 100
        ));
    }

    @GetMapping("/{eventId}")
    public ResponseEntity<HistoricalEvent> getEventDetails(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID eventId
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(timelineService.getEventDetails(userId, admin, eventId));
    }

    @PostMapping("/records/{recordId}")
    public ResponseEntity<HistoricalEvent> createRecordEvent(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID recordId,
        @Valid @RequestBody CreateTimelineEventRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        HistoricalEvent created = timelineService.createEventAndAssociateRecord(
            userId, admin, recordId, req.title(), req.description(),
            req.dateType(), req.datePrecision(), req.startDate(), req.endDate(),
            req.startYear(), req.endYear(), req.approximateYear(), req.calendarSystem(),
            req.displayDate(), req.historicalPeriodId(), req.uncertaintyExplanation(),
            req.sourceReference(), req.inferred()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
