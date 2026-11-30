package com.echoarchive.identity.application;

import com.echoarchive.identity.api.dto.AuthContextResponse;
import com.echoarchive.identity.api.dto.UpdateUserProfileRequest;
import com.echoarchive.identity.api.dto.UserProfileResponse;
import com.echoarchive.identity.domain.model.UserProfile;
import com.echoarchive.identity.domain.repository.UserProfileRepository;
import com.echoarchive.identity.infrastructure.persistence.UserProfileEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Identity service for user profile and authentication context
 */
@Service
@Transactional
public class IdentityService {

    private final UserProfileRepository userProfileRepository;

    public IdentityService(UserProfileRepository userProfileRepository) {
        this.userProfileRepository = userProfileRepository;
    }

    public UserProfileResponse getUserProfile(UUID userId) {
        var profile = userProfileRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        return toResponse(profile);
    }

    public UserProfileResponse updateUserProfile(UUID userId, UpdateUserProfileRequest request) {
        var profile = userProfileRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        // Update profile fields
        var updatedProfile = UserProfile.builder()
            .id(profile.getId())
            .displayName(request.displayName() != null ? request.displayName() : profile.getDisplayName())
            .email(profile.getEmail())
            .preferredLanguage(request.preferredLanguage() != null ? request.preferredLanguage() : profile.getPreferredLanguage())
            .status(profile.getStatus())
            .createdAt(profile.getCreatedAt())
            .updatedAt(java.time.Instant.now())
            .lastLoginAt(profile.getLastLoginAt())
            .build();

        var savedProfile = userProfileRepository.save(updatedProfile);
        return toResponse(savedProfile);
    }

    public AuthContextResponse getAuthContext(UUID userId) {
        var profile = userProfileRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        // Get user organizations (will be implemented in OrganizationService)
        var organizations = List.<AuthContextResponse.OrganizationContext>of();

        return new AuthContextResponse(
            new AuthContextResponse.UserContext(
                profile.getId(),
                profile.getDisplayName(),
                profile.getEmail(),
                profile.getStatus().name()
            ),
            organizations
        );
    }

    public AuthContextResponse.OrganizationContext[] getUserOrganizations(UUID userId) {
        // Placeholder - to be implemented with OrganizationService
        return new AuthContextResponse.OrganizationContext[0];
    }

    private UserProfileResponse toResponse(UserProfile profile) {
        return new UserProfileResponse(
            profile.getId(),
            profile.getDisplayName(),
            profile.getEmail(),
            profile.getPreferredLanguage(),
            profile.getStatus().name(),
            profile.getCreatedAt(),
            profile.getLastLoginAt()
        );
    }
}