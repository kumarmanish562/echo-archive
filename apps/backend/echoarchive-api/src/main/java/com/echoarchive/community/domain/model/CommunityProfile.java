package com.echoarchive.community.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CommunityProfile(
    UUID id,
    UUID userId,
    String displayName,
    String bio,
    String avatarUrl,
    List<String> languages,
    List<String> areasOfInterest,
    List<String> expertiseAreas,
    List<String> culturalKnowledgeAreas,
    List<String> publicAffiliations,
    Visibility profileVisibility,
    ReputationSummary recognition,
    Instant createdAt,
    Instant updatedAt
) {
    public enum Visibility {
        PUBLIC,
        COMMUNITY,
        ORGANIZATION,
        PRIVATE
    }

    public record ReputationSummary(
        int totalPoints,
        long approvedContributions,
        long helpfulAnnotations,
        long resolvedDiscussions,
        long reviewsCompleted,
        String level
    ) {
        public static String computeLevel(int points) {
            if (points >= 250) return "COMMUNITY_EXPERT";
            if (points >= 100) return "RESEARCH_CONTRIBUTOR";
            if (points >= 25) return "ACTIVE_CONTRIBUTOR";
            return "NEW_CONTRIBUTOR";
        }
    }
}
