package com.echoarchive.discovery.api;

import com.echoarchive.discovery.domain.model.DiscoveryEnums.RegionType;
import com.echoarchive.discovery.domain.model.GeographicModels.*;
import com.echoarchive.discovery.domain.port.DiscoveryAuthorizationPort;
import com.echoarchive.discovery.domain.service.GeographicDiscoveryService;
import com.echoarchive.shared.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/discovery/regions")
public class RegionalDiscoveryController {

    private final GeographicDiscoveryService geographicService;
    private final DiscoveryAuthorizationPort authorizationPort;

    public RegionalDiscoveryController(
        GeographicDiscoveryService geographicService,
        DiscoveryAuthorizationPort authorizationPort
    ) {
        this.geographicService = geographicService;
        this.authorizationPort = authorizationPort;
    }

    @GetMapping
    public ResponseEntity<List<GeographicRegion>> browseRegions(
        @CurrentUser UUID userId,
        @RequestParam(required = false) RegionType regionType,
        @RequestParam(required = false) UUID parentRegionId,
        @RequestParam(required = false) String countryCode,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "50") int limit
    ) {
        return ResponseEntity.ok(geographicService.browseRegions(userId, regionType, parentRegionId, countryCode, q, limit));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RegionSummary> getRegionDetails(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID id
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(geographicService.getRegionDetails(userId, admin, id));
    }

    @GetMapping("/{id}/records")
    public ResponseEntity<GeoJsonFeatureCollection> getRegionRecords(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID id,
        @RequestParam(required = false) List<UUID> categoryIds,
        @RequestParam(required = false) List<String> languageCodes,
        @RequestParam(required = false) List<UUID> historicalPeriodIds
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(geographicService.getMapFeatures(
            userId, admin, null, null, null, null, id, categoryIds, languageCodes, historicalPeriodIds, null, null
        ));
    }
}
