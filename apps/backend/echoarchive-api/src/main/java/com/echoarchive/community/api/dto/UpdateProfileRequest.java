package com.echoarchive.community.api.dto;

import com.echoarchive.community.domain.model.CommunityProfile;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UpdateProfileRequest(
    @Size(max = 150) String displayName,
    @Size(max = 2000) String bio,
    @Size(max = 500) String avatarUrl,
    List<String> languages,
    List<String> areasOfInterest,
    List<String> expertiseAreas,
    List<String> culturalKnowledgeAreas,
    List<String> publicAffiliations,
    CommunityProfile.Visibility profileVisibility
) {}
