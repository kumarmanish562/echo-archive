package com.echoarchive.discoveryintelligence.api.dto;

import com.echoarchive.discoveryintelligence.application.pathway.ResearchPathwayService.PathwayEdgeInput;
import com.echoarchive.discoveryintelligence.application.pathway.ResearchPathwayService.PathwayNodeInput;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.*;
import jakarta.validation.constraints.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class DiscoveryIntelligenceDtos {

    private DiscoveryIntelligenceDtos() {}

    public record RecommendQueryRequest(
        UUID contextRecordId,
        @Size(max = 500) String queryText,
        RecommendationCategory category,
        List<String> preferredLanguages,
        List<String> preferredRegions,
        List<UUID> categoryIds,
        List<UUID> historicalPeriodIds,
        UUID organizationId,
        boolean crossLanguage,
        @Min(1) @Max(50) Integer limit
    ) {}

    public record UpdateDiscoveryProfileRequest(
        List<String> preferredLanguages,
        List<String> preferredRegions,
        List<String> culturalCategories,
        List<UUID> historicalPeriodIds,
        List<String> interests,
        @Size(max = 30) String preferredDiscoveryMode,
        boolean personalizationEnabled,
        boolean trackingEnabled
    ) {}

    public record ProposeKnowledgeRelationshipRequest(
        @NotNull UUID sourceRecordId,
        @NotNull UUID targetRecordId,
        @NotNull KnowledgeRelationshipType relationshipType,
        @Size(max = 2000) String description,
        ProposalOrigin proposalOrigin,
        @DecimalMin("0.0") @DecimalMax("1.0") Double confidence,
        @Size(max = 2000) String evidenceAssessment,
        @NotEmpty List<Map<String, Object>> evidenceItems
    ) {}

    public record ReviewKnowledgeRelationshipRequest(
        @NotNull RelationshipReviewDecision decision,
        @Size(max = 2000) String reviewNotes
    ) {}

    public record SubmitFeedbackRequest(
        UUID recommendationItemId,
        UUID archiveRecordId,
        RecommendationCategory recommendationCategory,
        @NotNull FeedbackType feedbackType,
        @Size(max = 1000) String comment
    ) {}

    public record CreateResearchPathwayRequest(
        @NotBlank @Size(max = 250) String title,
        @Size(max = 2000) String description,
        UUID rootRecordId,
        PathwayVisibility visibility,
        Map<String, Object> filters,
        @NotEmpty List<PathwayNodeInput> nodes,
        List<PathwayEdgeInput> edges
    ) {}

    public record UpdateRankingWeightsRequest(
        @Size(max = 80) String configName,
        @DecimalMin("0.0") @DecimalMax("10.0") double semanticWeight,
        @DecimalMin("0.0") @DecimalMax("10.0") double relationshipWeight,
        @DecimalMin("0.0") @DecimalMax("10.0") double languageWeight,
        @DecimalMin("0.0") @DecimalMax("10.0") double periodWeight,
        @DecimalMin("0.0") @DecimalMax("10.0") double categoryWeight,
        @DecimalMin("0.0") @DecimalMax("10.0") double geographicWeight,
        @Min(1) @Max(20) int maxSameCollection,
        boolean enabled
    ) {}
}
