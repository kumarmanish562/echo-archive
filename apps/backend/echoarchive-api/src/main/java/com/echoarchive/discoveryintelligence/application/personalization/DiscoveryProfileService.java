package com.echoarchive.discoveryintelligence.application.personalization;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.FeedbackType;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.RecommendationCategory;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.DiscoveryProfile;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.RecommendationFeedback;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceAuthorizationPort;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * User-controlled discovery preference & feedback service.
 * Enforces opt-in/opt-out control and forbids storing or inferring sensitive demographic attributes.
 */
@Service
public class DiscoveryProfileService {

    private static final Set<String> DISALLOWED_SENSITIVE_TERMS = Set.of(
        "religion", "caste", "ethnicity", "race", "political", "sect", "tribe_membership"
    );

    private final DiscoveryIntelligenceRepository repository;
    private final DiscoveryIntelligenceAuthorizationPort authorizationPort;

    public DiscoveryProfileService(
        DiscoveryIntelligenceRepository repository,
        DiscoveryIntelligenceAuthorizationPort authorizationPort
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
    }

    public DiscoveryProfile getProfile(UUID userId, boolean platformAdmin) {
        authorizationPort.assertUserActive(userId);
        return repository.findDiscoveryProfile(userId)
            .orElse(DiscoveryProfile.defaultFor(userId));
    }

    @Transactional
    public DiscoveryProfile updateProfile(UUID userId, boolean platformAdmin, DiscoveryProfile input) {
        authorizationPort.assertPermission(userId, null, "discovery_intelligence.profile.manage", platformAdmin);
        validateInterests(input.interests());

        DiscoveryProfile sanitized = new DiscoveryProfile(
            userId,
            safeList(input.preferredLanguages()),
            safeList(input.preferredRegions()),
            safeList(input.culturalCategories()),
            input.historicalPeriodIds() != null ? input.historicalPeriodIds() : List.of(),
            safeList(input.interests()),
            input.preferredDiscoveryMode() != null && !input.preferredDiscoveryMode().isBlank()
                ? input.preferredDiscoveryMode()
                : "HYBRID",
            input.personalizationEnabled(),
            input.trackingEnabled(),
            Instant.now()
        );
        return repository.saveDiscoveryProfile(sanitized);
    }

    @Transactional
    public void clearProfile(UUID userId, boolean platformAdmin) {
        authorizationPort.assertPermission(userId, null, "discovery_intelligence.profile.manage", platformAdmin);
        repository.deleteDiscoveryProfile(userId);
    }

    @Transactional
    public RecommendationFeedback submitFeedback(
        UUID userId,
        boolean platformAdmin,
        UUID recommendationItemId,
        UUID archiveRecordId,
        RecommendationCategory category,
        FeedbackType feedbackType,
        String comment
    ) {
        authorizationPort.assertPermission(userId, null, "discovery_intelligence.feedback.submit", platformAdmin);
        if (archiveRecordId != null && !authorizationPort.isRecordViewable(userId, archiveRecordId, platformAdmin)) {
            throw new org.springframework.security.access.AccessDeniedException(
                "Not authorized to reference archive record in feedback: " + archiveRecordId
            );
        }
        RecommendationFeedback feedback = new RecommendationFeedback(
            UUID.randomUUID(),
            recommendationItemId,
            userId,
            archiveRecordId,
            category != null ? category : RecommendationCategory.PERSONALIZED,
            feedbackType,
            comment != null && comment.length() > 1000 ? comment.substring(0, 1000) : comment,
            Instant.now()
        );
        return repository.saveFeedback(feedback);
    }

    private void validateInterests(List<String> interests) {
        if (interests == null) {
            return;
        }
        for (String interest : interests) {
            if (interest == null) {
                continue;
            }
            String lower = interest.toLowerCase(Locale.ROOT).trim();
            for (String forbidden : DISALLOWED_SENSITIVE_TERMS) {
                if (lower.startsWith(forbidden + ":") || lower.equals(forbidden)) {
                    throw new IllegalArgumentException(
                        "Personal discovery interests cannot store sensitive personal identity attributes"
                    );
                }
            }
        }
    }

    private List<String> safeList(List<String> raw) {
        if (raw == null) {
            return List.of();
        }
        return raw.stream()
            .filter(s -> s != null && !s.isBlank())
            .map(String::trim)
            .distinct()
            .limit(30)
            .toList();
    }
}
