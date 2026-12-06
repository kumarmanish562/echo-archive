package com.echoarchive.community.domain.service;

import com.echoarchive.community.domain.model.CommunityNotFoundException;
import com.echoarchive.community.domain.model.CommunityProfile;
import com.echoarchive.community.domain.model.CommunityProfile.ReputationSummary;
import com.echoarchive.community.domain.model.CommunityProfile.Visibility;
import com.echoarchive.community.domain.port.CommunityAuthorizationPort;
import com.echoarchive.community.domain.port.CommunityRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class CommunityProfileService {

    private final CommunityRepository repository;
    private final CommunityAuthorizationPort authorizationPort;

    public CommunityProfileService(CommunityRepository repository, CommunityAuthorizationPort authorizationPort) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
    }

    public CommunityProfile getOrCreateMyProfile(UUID userId) {
        authorizationPort.assertUserActive(userId);
        ReputationSummary stats = repository.computeReputationSummary(userId);
        return repository.findProfileByUserId(userId)
            .map(p -> withStats(p, stats))
            .orElseGet(() -> repository.upsertProfile(new CommunityProfile(
                UUID.randomUUID(),
                userId,
                "Community Member",
                "",
                null,
                List.of("en"),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                Visibility.PUBLIC,
                stats,
                Instant.now(),
                Instant.now()
            )));
    }

    public CommunityProfile updateMyProfile(
        UUID userId,
        String displayName,
        String bio,
        String avatarUrl,
        List<String> languages,
        List<String> areasOfInterest,
        List<String> expertiseAreas,
        List<String> culturalKnowledgeAreas,
        List<String> publicAffiliations,
        Visibility visibility
    ) {
        CommunityProfile existing = getOrCreateMyProfile(userId);
        String cleanName = (displayName == null || displayName.isBlank()) ? existing.displayName() : displayName.trim();
        if (cleanName.length() > 150) {
            cleanName = cleanName.substring(0, 150);
        }
        CommunityProfile updated = new CommunityProfile(
            existing.id(),
            userId,
            cleanName,
            bio != null ? bio.trim() : existing.bio(),
            avatarUrl != null ? avatarUrl.trim() : existing.avatarUrl(),
            languages != null ? List.copyOf(languages) : existing.languages(),
            areasOfInterest != null ? List.copyOf(areasOfInterest) : existing.areasOfInterest(),
            expertiseAreas != null ? List.copyOf(expertiseAreas) : existing.expertiseAreas(),
            culturalKnowledgeAreas != null ? List.copyOf(culturalKnowledgeAreas) : existing.culturalKnowledgeAreas(),
            publicAffiliations != null ? List.copyOf(publicAffiliations) : existing.publicAffiliations(),
            visibility != null ? visibility : existing.profileVisibility(),
            existing.recognition(),
            existing.createdAt(),
            Instant.now()
        );
        return withStats(repository.upsertProfile(updated), repository.computeReputationSummary(userId));
    }

    public CommunityProfile getVisibleProfile(UUID targetUserId, UUID viewerUserId, boolean isPlatformAdmin) {
        authorizationPort.assertUserActive(viewerUserId);
        CommunityProfile profile = repository.findProfileByUserId(targetUserId)
            .orElseThrow(() -> new CommunityNotFoundException("Community profile not found: " + targetUserId));

        if (!isPlatformAdmin && !targetUserId.equals(viewerUserId) && profile.profileVisibility() == Visibility.PRIVATE) {
            throw new AccessDeniedException("This community profile is private");
        }
        return withStats(profile, repository.computeReputationSummary(targetUserId));
    }

    private CommunityProfile withStats(CommunityProfile p, ReputationSummary stats) {
        return new CommunityProfile(
            p.id(), p.userId(), p.displayName(), p.bio(), p.avatarUrl(),
            p.languages(), p.areasOfInterest(), p.expertiseAreas(), p.culturalKnowledgeAreas(),
            p.publicAffiliations(), p.profileVisibility(), stats, p.createdAt(), p.updatedAt()
        );
    }
}
