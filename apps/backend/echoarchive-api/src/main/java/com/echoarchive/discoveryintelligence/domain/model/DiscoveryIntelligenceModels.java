package com.echoarchive.discoveryintelligence.domain.model;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class DiscoveryIntelligenceModels {

    private DiscoveryIntelligenceModels() {}

    public record ViewerIdentity(
        UUID userId,
        boolean platformAdmin,
        boolean authenticated
    ) {
        public static ViewerIdentity anonymous() {
            return new ViewerIdentity(null, false, false);
        }
    }

    public record ArchiveCandidateMetadata(
        UUID archiveRecordId,
        UUID collectionId,
        UUID organizationId,
        UUID categoryId,
        String categoryName,
        String title,
        String description,
        String originalLanguage,
        String originalScript,
        String dialect,
        List<String> translationLanguages,
        String translationStatus,
        String region,
        UUID historicalPeriodId,
        String historicalPeriodName,
        String visibility,
        String status,
        boolean aiIndexingAllowed,
        Instant updatedAt
    ) {}

    public record EvidenceRef(
        UUID sourceRecordId,
        String sourceType,
        String sourceReference,
        UUID knowledgeDocumentId,
        UUID knowledgeChunkId,
        String excerpt
    ) {}

    public record CandidateSignal(
        String signalType,
        double score,
        String description,
        List<EvidenceRef> evidenceRefs
    ) {}

    public record RecommendationCandidate(
        ArchiveCandidateMetadata record,
        double semanticScore,
        double relationshipScore,
        double languageScore,
        double periodScore,
        double categoryScore,
        double geographicScore,
        String matchedSourceType,
        String embeddingModel,
        String embeddingModelVersion,
        List<CandidateSignal> signals,
        List<EvidenceRef> evidence
    ) {}

    public record RecommendationReason(
        String type,
        String description,
        Double weightContribution
    ) {}

    public record Recommendation(
        UUID itemId,
        UUID archiveRecordId,
        UUID collectionId,
        UUID organizationId,
        String title,
        String originalLanguage,
        String originalScript,
        String dialect,
        List<String> availableTranslations,
        String translationStatus,
        String region,
        String historicalPeriodName,
        RecommendationCategory recommendationType,
        double score,
        String uncertaintyNote,
        List<RecommendationReason> reasons,
        List<EvidenceRef> evidence,
        String naturalLanguageSummary
    ) {}

    public record RecommendationRequest(
        UUID userId,
        boolean platformAdmin,
        UUID contextRecordId,
        String queryText,
        RecommendationCategory category,
        List<String> preferredLanguages,
        List<String> preferredRegions,
        List<UUID> categoryIds,
        List<UUID> historicalPeriodIds,
        UUID organizationId,
        boolean crossLanguage,
        int limit
    ) {}

    public record RecommendationResponse(
        UUID runId,
        RecommendationCategory category,
        boolean personalized,
        boolean crossLanguage,
        String rankingModelName,
        long latencyMs,
        int totalCandidatesEvaluated,
        List<Recommendation> recommendations,
        String emptyStateReason
    ) {}

    public record DiscoveryProfile(
        UUID userId,
        List<String> preferredLanguages,
        List<String> preferredRegions,
        List<String> culturalCategories,
        List<UUID> historicalPeriodIds,
        List<String> interests,
        String preferredDiscoveryMode,
        boolean personalizationEnabled,
        boolean trackingEnabled,
        Instant updatedAt
    ) {
        public static DiscoveryProfile defaultFor(UUID userId) {
            return new DiscoveryProfile(
                userId, List.of(), List.of(), List.of(), List.of(), List.of(),
                "HYBRID", false, false, Instant.now()
            );
        }
    }

    public record RankingWeights(
        String configName,
        double semanticWeight,
        double relationshipWeight,
        double languageWeight,
        double periodWeight,
        double categoryWeight,
        double geographicWeight,
        int maxSameCollection,
        boolean enabled
    ) {}

    public record CulturalEntity(
        UUID id,
        EntityType entityType,
        String canonicalTable,
        UUID canonicalId,
        String displayName,
        String languageCode,
        String dialect,
        UUID organizationId,
        Map<String, Object> metadata,
        UUID createdBy,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record RelationshipEvidence(
        UUID id,
        UUID relationshipId,
        UUID sourceRecordId,
        UUID knowledgeDocumentId,
        UUID knowledgeChunkId,
        Map<String, Object> sourceReference,
        String excerpt,
        UUID addedBy,
        Instant createdAt
    ) {}

    public record KnowledgeRelationship(
        UUID id,
        UUID sourceRecordId,
        UUID targetRecordId,
        UUID sourceEntityId,
        UUID targetEntityId,
        EntityType sourceEntityType,
        EntityType targetEntityType,
        KnowledgeRelationshipType relationshipType,
        String description,
        RelationshipStatus status,
        ProposalOrigin proposalOrigin,
        Double confidence,
        String evidenceAssessment,
        UUID organizationId,
        UUID createdBy,
        UUID reviewedBy,
        Instant reviewedAt,
        String reviewNotes,
        List<RelationshipEvidence> evidence,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record RelationshipReviewEntry(
        UUID id,
        UUID relationshipId,
        RelationshipStatus previousStatus,
        RelationshipStatus newStatus,
        UUID reviewerId,
        String reviewNotes,
        Instant createdAt
    ) {}

    public record GraphNode(
        UUID nodeId,
        UUID archiveRecordId,
        EntityType entityType,
        String label,
        String originalLanguage,
        String region,
        String historicalPeriodName,
        int hopDistance
    ) {}

    public record GraphEdge(
        UUID relationshipId,
        UUID sourceNodeId,
        UUID targetNodeId,
        KnowledgeRelationshipType relationshipType,
        RelationshipStatus status,
        String description,
        List<EvidenceRef> evidence,
        String provenanceNote
    ) {}

    public record RelationshipGraph(
        UUID rootRecordId,
        int requestedDepth,
        int maxDepthEnforced,
        boolean truncatedByLimit,
        String provenancePolicyNote,
        List<GraphNode> nodes,
        List<GraphEdge> edges
    ) {}

    public record PathwayNode(
        UUID id,
        UUID archiveRecordId,
        UUID entityId,
        String title,
        String originalLanguage,
        String region,
        String historicalPeriodName,
        int stepOrder,
        String note
    ) {}

    public record PathwayEdge(
        UUID id,
        UUID sourceNodeId,
        UUID targetNodeId,
        UUID relationshipId,
        KnowledgeRelationshipType relationshipType,
        List<EvidenceRef> evidenceReferences
    ) {}

    public record ResearchPathway(
        UUID id,
        UUID ownerUserId,
        UUID organizationId,
        String title,
        String description,
        UUID rootRecordId,
        PathwayVisibility visibility,
        Map<String, Object> filters,
        List<PathwayNode> nodes,
        List<PathwayEdge> edges,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record ResearchPathwaySummary(
        UUID id,
        UUID ownerUserId,
        String title,
        String description,
        UUID rootRecordId,
        PathwayVisibility visibility,
        int nodeCount,
        Instant updatedAt
    ) {}

    public record RecommendationFeedback(
        UUID id,
        UUID recommendationItemId,
        UUID userId,
        UUID archiveRecordId,
        RecommendationCategory recommendationCategory,
        FeedbackType feedbackType,
        String comment,
        Instant createdAt
    ) {}

    public record DiscoveryHomeResponse(
        DiscoveryProfile profile,
        List<Recommendation> recommendedForYou,
        List<Recommendation> relatedToContext,
        List<Recommendation> crossLanguageDiscoveries,
        List<Recommendation> regionalHighlights,
        List<Recommendation> historicalHighlights,
        List<Recommendation> recentlyAddedPublic,
        List<ResearchPathwaySummary> featuredPathways
    ) {}

    public record DiscoveryIntelligenceMetrics(
        long totalRecommendationRuns,
        long totalFeedbackCount,
        Map<FeedbackType, Long> feedbackBreakdown,
        double relevantFeedbackRatio,
        long activeRelationshipsCount,
        long pendingReviewRelationshipsCount
    ) {}
}
