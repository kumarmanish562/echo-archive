package com.echoarchive.discoveryintelligence.domain.port;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.*;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface DiscoveryIntelligenceRepository {

    Optional<ArchiveCandidateMetadata> findArchiveRecordMetadata(UUID recordId);

    Map<UUID, ArchiveCandidateMetadata> findArchiveRecordMetadataByIds(List<UUID> recordIds);

    List<ArchiveCandidateMetadata> findRelatedByLanguage(List<String> languageCodes, UUID excludeRecordId, int limit);

    List<ArchiveCandidateMetadata> findRelatedByRegions(List<String> regions, UUID excludeRecordId, int limit);

    List<ArchiveCandidateMetadata> findRelatedByHistoricalPeriods(List<UUID> historicalPeriodIds, UUID excludeRecordId, int limit);

    List<ArchiveCandidateMetadata> findRelatedByCategories(List<UUID> categoryIds, UUID excludeRecordId, int limit);

    List<ArchiveCandidateMetadata> findRecentlyPublishedPublic(int limit);

    Optional<DiscoveryProfile> findDiscoveryProfile(UUID userId);

    DiscoveryProfile saveDiscoveryProfile(DiscoveryProfile profile);

    void deleteDiscoveryProfile(UUID userId);

    RankingWeights findActiveRankingWeights();

    RankingWeights saveRankingWeights(RankingWeights weights, UUID updatedBy);

    List<KnowledgeRelationship> findRelationshipsForRecord(UUID recordId, boolean activeOnly);

    Optional<KnowledgeRelationship> findRelationshipById(UUID relationshipId);

    List<KnowledgeRelationship> findRelationshipsByStatus(RelationshipStatus status, int limit);

    KnowledgeRelationship saveRelationship(KnowledgeRelationship relationship);

    KnowledgeRelationship updateRelationshipStatus(
        UUID relationshipId,
        RelationshipStatus previousStatus,
        RelationshipStatus newStatus,
        UUID reviewerId,
        String reviewNotes
    );

    List<RelationshipReviewEntry> findRelationshipReviewHistory(UUID relationshipId);

    CulturalEntity saveCulturalEntity(CulturalEntity entity);

    Optional<CulturalEntity> findCulturalEntityById(UUID id);

    void saveRecommendationRun(
        UUID runId,
        UUID userId,
        UUID contextRecordId,
        RecommendationCategory category,
        String configName,
        int candidateCount,
        int returnedCount,
        long latencyMs,
        boolean personalized,
        List<Recommendation> items
    );

    RecommendationFeedback saveFeedback(RecommendationFeedback feedback);

    DiscoveryIntelligenceMetrics getMetrics();

    ResearchPathway saveResearchPathway(ResearchPathway pathway);

    Optional<ResearchPathway> findResearchPathwayById(UUID pathwayId);

    List<ResearchPathwaySummary> findVisibleResearchPathways(UUID userId, boolean platformAdmin, int limit);

    void deleteResearchPathway(UUID pathwayId);
}
