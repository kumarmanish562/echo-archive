package com.echoarchive.identity;

import com.echoarchive.identity.api.dto.AuthContextResponse;
import com.echoarchive.identity.api.dto.UpdateUserProfileRequest;
import com.echoarchive.identity.api.dto.UserProfileResponse;
import com.echoarchive.identity.application.IdentityService;
import com.echoarchive.identity.domain.model.UserProfile;
import com.echoarchive.identity.domain.repository.UserProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class IdentityServiceTest {

    @Mock
    private UserProfileRepository userProfileRepository;

    @InjectMocks
    private IdentityService identityService;

    private UUID userId;
    private UserProfile userProfile;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        userId = UUID.randomUUID();
        userProfile = UserProfile.builder()
            .id(userId)
            .displayName("Test User")
            .email("test@example.com")
            .build();
    }

    @Test
    void getUserProfile_returnsUserProfile() {
        // Given
        when(userProfileRepository.findById(userId)).thenReturn(Optional.of(userProfile));

        // When
        UserProfileResponse response = identityService.getUserProfile(userId);

        // Then
        assertNotNull(response);
        assertEquals(userId, response.id());
        assertEquals("Test User", response.displayName());
        assertEquals("test@example.com", response.email());
        verify(userProfileRepository, times(1)).findById(userId);
    }

    @Test
    void getUserProfile_throwsException_whenUserNotFound() {
        // Given
        when(userProfileRepository.findById(userId)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            identityService.getUserProfile(userId);
        });
    }

    @Test
    void updateUserProfile_returnsUpdatedProfile() {
        // Given
        var request = new UpdateUserProfileRequest("Updated Name", "en", null, null, null);
        when(userProfileRepository.findById(userId)).thenReturn(Optional.of(userProfile));
        when(userProfileRepository.save(any(UserProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        // When
        UserProfileResponse response = identityService.updateUserProfile(userId, request);

        // Then
        assertNotNull(response);
        assertEquals("Updated Name", response.displayName());
        verify(userProfileRepository, times(1)).save(any(UserProfile.class));
    }

    @Test
    void getAuthContext_returnsAuthContext() {
        // Given
        when(userProfileRepository.findById(userId)).thenReturn(Optional.of(userProfile));

        // When
        AuthContextResponse context = identityService.getAuthContext(userId);

        // Then
        assertNotNull(context);
        assertNotNull(context.user());
        assertEquals(userId, context.user().id());
        assertEquals("Test User", context.user().displayName());
        verify(userProfileRepository, times(1)).findById(userId);
    }
}