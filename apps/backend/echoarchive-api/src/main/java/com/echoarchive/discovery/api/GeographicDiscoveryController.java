package com.echoarchive.discovery.api;

import com.echoarchive.discovery.api.dto.DiscoveryDtos.*;
import com.echoarchive.discovery.domain.model.GeographicModels.*;
import com.echoarchive.discovery.domain.port.DiscoveryAuthorizationPort;
import com.echoarchive.discovery.domain.service.GeographicDiscoveryService;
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
public class GeographicDiscoveryController {

    private final GeographicDiscoveryService geographicService;
    private final DiscoveryAuthorizationPort authorizationPort;

    public GeographicDiscoveryController(
        GeographicDiscoveryService geographicService,
        DiscoveryAuthorizationPort authorizationPort
    ) {
        this.geographicService = geographicService;
        this.authorizationPort = authorizationPort;
    }

    @GetMapping("/map")
    public ResponseEntity<GeoJsonFeatureCollection> getMap(
        @CurrentUser UUID userId,
        Authentication auth,
        @RequestParam(required = false) Double west,
        @RequestParam(required = false) Double south,
        @RequestParam(required = false) Double east,
        @RequestParam(required = false) Double north,
        @RequestParam(required = false) UUID regionId,
        @RequestParam(required = false) List<UUID> categoryIds,
        @RequestParam(required = false) List<String> languageCodes,
        @RequestParam(required = false) List<UUID> historicalPeriodIds,
        @RequestParam(required = false) Integer maxFeatures
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(geographicService.getMapFeatures(
            userId, admin, west, south, east, north, regionId, categoryIds, languageCodes, historicalPeriodIds, null, maxFeatures
        ));
    }

    @GetMapping("/map/clusters")
    public ResponseEntity<GeoJsonFeatureCollection> getMapClusters(
        @CurrentUser UUID userId,
        Authentication auth,
        @RequestParam(required = false) Double west,
        @RequestParam(required = false) Double south,
        @RequestParam(required = false) Double east,
        @RequestParam(required = false) Double north,
        @RequestParam(required = false) UUID regionId,
        @RequestParam(required = false) List<UUID> categoryIds,
        @RequestParam(required = false) List<String> languageCodes,
        @RequestParam(required = false) List<UUID> historicalPeriodIds,
        @RequestParam(required = false) Double gridDegrees
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(geographicService.getMapClusters(
            userId, admin, west, south, east, north, regionId, categoryIds, languageCodes, historicalPeriodIds, null, gridDegrees
        ));
    }

    @GetMapping("/locations/{id}")
    public ResponseEntity<GeographicDisplayLocation> getLocation(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID id,
        @RequestParam(required = false) UUID organizationId,
        @RequestParam(required = false) UUID collectionId
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(geographicService.getAuthorizedLocation(userId, admin, id, organizationId, collectionId));
    }

    @PostMapping("/locations")
    public ResponseEntity<GeographicLocation> createLocation(
        @CurrentUser UUID userId,
        Authentication auth,
        @Valid @RequestBody CreateLocationRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        GeographicLocation created = geographicService.createLocation(
            userId, admin, req.organizationId(), req.name(), req.alternateNames(),
            req.countryCode(), req.administrativeLevel1(), req.administrativeLevel2(), req.administrativeLevel3(),
            req.locality(), req.locationType(), req.longitude(), req.latitude(),
            req.publicLongitude(), req.publicLatitude(), req.precision(), req.sourceReference()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/records/{recordId}/locations")
    public ResponseEntity<GeographicAssociation> associateRecordLocation(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID recordId,
        @Valid @RequestBody AssociateLocationRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        GeographicAssociation assoc = geographicService.associateArchiveLocation(
            userId, admin, recordId, req.locationId(), req.regionId(), req.associationType(),
            req.precision(), req.originalPlaceName(), req.description(), req.sourceReference(), req.inferred()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(assoc);
    }

    @PutMapping("/locations/{id}/policy")
    public ResponseEntity<GeographicDisclosurePolicy> updateDisclosurePolicy(
        @CurrentUser UUID userId,
        Authentication auth,
        @PathVariable UUID id,
        @Valid @RequestBody UpdateDisclosurePolicyRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(geographicService.updateDisclosurePolicy(
            userId, admin, req.organizationId(), id, req.collectionId(),
            req.visibility(), req.generalizationLevel(), req.minimumDisplayScale(),
            req.reasonCode(), req.expiresAt()
        ));
    }

    @GetMapping("/geographic-suggestions")
    public ResponseEntity<List<GeographicNameVariant>> searchSuggestions(
        @CurrentUser UUID userId,
        @RequestParam String q,
        @RequestParam(defaultValue = "20") int limit
    ) {
        return ResponseEntity.ok(geographicService.searchPlaceSuggestions(userId, q, limit));
    }
}
