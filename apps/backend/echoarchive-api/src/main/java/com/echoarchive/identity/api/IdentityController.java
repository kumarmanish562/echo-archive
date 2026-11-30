package com.echoarchive.identity.api;

import com.echoarchive.identity.api.dto.AuthContextResponse;
import com.echoarchive.identity.api.dto.UpdateUserProfileRequest;
import com.echoarchive.identity.api.dto.UserProfileResponse;
import com.echoarchive.identity.application.IdentityService;
import com.echoarchive.shared.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Identity API controller
 */
@RestController
@RequestMapping("/api/v1")
public class IdentityController {

    private final IdentityService identityService;

    public IdentityController(IdentityService identityService) {
        this.identityService = identityService;
    }

    @GetMapping("/auth/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AuthContextResponse> getAuthContext(@CurrentUser UUID userId) {
        var context = identityService.getAuthContext(userId);
        return ResponseEntity.ok(context);
    }

    @GetMapping("/users/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserProfileResponse> getMyProfile(@CurrentUser UUID userId) {
        var profile = identityService.getUserProfile(userId);
        return ResponseEntity.ok(profile);
    }

    @PatchMapping("/users/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserProfileResponse> updateMyProfile(
        @CurrentUser UUID userId,
        @RequestBody UpdateUserProfileRequest request
    ) {
        var profile = identityService.updateUserProfile(userId, request);
        return ResponseEntity.ok(profile);
    }

    @GetMapping("/users/me/organizations")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AuthContextResponse.OrganizationContext[]> getMyOrganizations(
        @CurrentUser UUID userId
    ) {
        var organizations = identityService.getUserOrganizations(userId);
        return ResponseEntity.ok(organizations);
    }
}