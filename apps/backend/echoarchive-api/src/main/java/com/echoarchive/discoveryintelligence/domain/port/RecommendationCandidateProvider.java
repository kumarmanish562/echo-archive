package com.echoarchive.discoveryintelligence.domain.port;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.DiscoveryProfile;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.RecommendationCandidate;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.RecommendationRequest;

import java.util.List;

/**
 * Modular candidate generator feeding the hybrid recommendation pipeline.
 */
public interface RecommendationCandidateProvider {

    String providerName();

    List<RecommendationCandidate> generateCandidates(RecommendationRequest request, DiscoveryProfile profile);
}
