package com.echoarchive.discoveryintelligence.domain.port;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.RankingWeights;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.RecommendationCandidate;

import java.util.List;

/**
 * Deterministic, configurable ranking strategy combining multi-signal heritage relevance scores.
 */
public interface RecommendationRanker {

    List<RecommendationCandidate> rank(
        List<RecommendationCandidate> candidates,
        RankingWeights weights,
        int limit
    );
}
