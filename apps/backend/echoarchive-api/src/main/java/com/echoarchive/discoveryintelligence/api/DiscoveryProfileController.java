package com.echoarchive.discoveryintelligence.api;

import com.echoarchive.discoveryintelligence.api.dto.DiscoveryIntelligenceDtos.UpdateDiscoveryProfileRequest;
import com.echoarchive.discoveryintelligence.application.personalization.DiscoveryProfileService;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.DiscoveryProfile;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceAuthorizationPort;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/discovery-intelligence/profile")
public class DiscoveryProfileController {

    private final DiscoveryProfileService profileService;
    private final DiscoveryIntelligenceAuthorizationPort authorizationPort;

    public DiscoveryProfileController(
        DiscoveryProfileService profileService,
        DiscoveryIntelligenceAuthorizationPort authorizationPort
    ) {
        this.profileService = profileService;
        this.authorizationPort = authorizationPort;
    }

    @GetMapping
    public ResponseEntity<DiscoveryProfile> getProfile(
        @CurrentUser UUID userId,
        Authentication auth
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(profileService.getProfile(userId, admin));
    }

    @PutMapping
    public ResponseEntity<DiscoveryProfile> updateProfile(
        @CurrentUser UUID userId,
        Authentication auth,
        @Valid @RequestBody UpdateDiscoveryProfileRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        DiscoveryProfile input = new DiscoveryProfile(
            userId,
            req.preferredLanguages(),
            req.preferredRegions(),
            req.culturalCategories(),
            req.historicalPeriodIds(),
            req.interests(),
            req.preferredDiscoveryMode(),
            req.personalizationEnabled(),
            req.trackingEnabled(),
            Instant.now()
        );
        return ResponseEntity.ok(profileService.updateProfile(userId, admin, input));
    }

    @DeleteMapping
    public ResponseEntity<Void> clearProfile(
        @CurrentUser UUID userId,
        Authentication auth
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        profileService.clearProfile(userId, admin);
        return ResponseEntity.noContent().build();
    }
}
