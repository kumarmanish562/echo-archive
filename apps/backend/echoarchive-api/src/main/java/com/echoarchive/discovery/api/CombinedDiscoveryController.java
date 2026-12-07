package com.echoarchive.discovery.api;

import com.echoarchive.discovery.api.dto.DiscoveryDtos.SaveViewRequest;
import com.echoarchive.discovery.domain.model.DiscoveryEnums.DatePrecision;
import com.echoarchive.discovery.domain.model.DiscoveryEnums.DateType;
import com.echoarchive.discovery.domain.model.TimelineAndRelationshipModels.SavedDiscoveryView;
import com.echoarchive.discovery.domain.port.DiscoveryAuthorizationPort;
import com.echoarchive.discovery.domain.service.CombinedDiscoveryService;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/discovery")
public class CombinedDiscoveryController {

    private final CombinedDiscoveryService combinedService;
    private final DiscoveryAuthorizationPort authorizationPort;

    public CombinedDiscoveryController(
        CombinedDiscoveryService combinedService,
        DiscoveryAuthorizationPort authorizationPort
    ) {
        this.combinedService = combinedService;
        this.authorizationPort = authorizationPort;
    }

    @GetMapping("/explore")
    public ResponseEntity<CombinedDiscoveryService.CombinedDiscoveryResult> explore(
        @CurrentUser UUID userId,
        Authentication auth,
        @RequestParam(required = false) String q,
        @RequestParam(required = false) Double west,
        @RequestParam(required = false) Double south,
        @RequestParam(required = false) Double east,
        @RequestParam(required = false) Double north,
        @RequestParam(required = false) UUID regionId,
        @RequestParam(required = false) List<UUID> categoryIds,
        @RequestParam(required = false) List<String> languageCodes,
        @RequestParam(required = false) List<UUID> historicalPeriodIds,
        @RequestParam(required = false) Integer fromYear,
        @RequestParam(required = false) Integer toYear,
        @RequestParam(required = false) List<DateType> dateTypes,
        @RequestParam(required = false) List<DatePrecision> datePrecisions,
        @RequestParam(defaultValue = "false") boolean cluster,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "50") int size
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(combinedService.explore(
            userId, admin, q, west, south, east, north, regionId, categoryIds, languageCodes,
            historicalPeriodIds, fromYear, toYear, dateTypes, datePrecisions, cluster, page, size
        ));
    }

    @PostMapping("/saved-views")
    public ResponseEntity<SavedDiscoveryView> createSavedView(
        @CurrentUser UUID userId,
        @Valid @RequestBody SaveViewRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(combinedService.createSavedView(userId, req.name(), req.description(), req.filterState(), req.viewport()));
    }

    @GetMapping("/saved-views")
    public ResponseEntity<List<SavedDiscoveryView>> listSavedViews(@CurrentUser UUID userId) {
        return ResponseEntity.ok(combinedService.listSavedViews(userId));
    }

    @PatchMapping("/saved-views/{id}")
    public ResponseEntity<SavedDiscoveryView> updateSavedView(
        @CurrentUser UUID userId,
        @PathVariable UUID id,
        @RequestBody SaveViewRequest req
    ) {
        return ResponseEntity.ok(combinedService.updateSavedView(userId, id, req.name(), req.description(), req.filterState(), req.viewport()));
    }

    @DeleteMapping("/saved-views/{id}")
    public ResponseEntity<Void> deleteSavedView(
        @CurrentUser UUID userId,
        @PathVariable UUID id
    ) {
        combinedService.deleteSavedView(userId, id);
        return ResponseEntity.noContent().build();
    }
}
