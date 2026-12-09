package com.echoarchive.discoveryintelligence.domain.port;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.RecommendationCategory;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.RankingWeights;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.Recommendation;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.RecommendationCandidate;

import java.util.UUID;

/**
 * Generates structured, evidence-backed explanations for recommended archive records.
 */
public interface RecommendationExplainer {

    Recommendation explain(
        UUID itemId,
        RecommendationCandidate candidate,
        RankingWeights weights,
        RecommendationCategory requestedCategory,
        boolean crossLanguage
    );
}
