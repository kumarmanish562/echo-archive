package com.echoarchive.community.api;

import com.echoarchive.community.api.dto.UpdateProfileRequest;
import com.echoarchive.community.domain.model.CommunityProfile;
import com.echoarchive.community.domain.port.CommunityAuthorizationPort;
import com.echoarchive.community.domain.service.CommunityProfileService;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/community/profiles")
public class CommunityProfileController {

    private final CommunityProfileService profileService;
    private final CommunityAuthorizationPort authorizationPort;

    public CommunityProfileController(CommunityProfileService profileService, CommunityAuthorizationPort authorizationPort) {
        this.profileService = profileService;
        this.authorizationPort = authorizationPort;
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CommunityProfile> getMyProfile(@CurrentUser UUID userId) {
        return ResponseEntity.ok(profileService.getOrCreateMyProfile(userId));
    }

    @PatchMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CommunityProfile> updateMyProfile(
        @CurrentUser UUID userId,
        @Valid @RequestBody UpdateProfileRequest req
    ) {
        return ResponseEntity.ok(profileService.updateMyProfile(
            userId,
            req.displayName(),
            req.bio(),
            req.avatarUrl(),
            req.languages(),
            req.areasOfInterest(),
            req.expertiseAreas(),
            req.culturalKnowledgeAreas(),
            req.publicAffiliations(),
            req.profileVisibility()
        ));
    }

    @GetMapping("/{userId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CommunityProfile> getProfile(
        @PathVariable UUID userId,
        @CurrentUser UUID viewerUserId,
        Authentication authentication
    ) {
        return ResponseEntity.ok(profileService.getVisibleProfile(
            userId, viewerUserId, authorizationPort.isPlatformAdmin(authentication)
        ));
    }
}
