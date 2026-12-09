package com.echoarchive.discoveryintelligence.application.recommendation;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.DiscoveryProfile;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.RecommendationCandidate;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.RecommendationRequest;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceRepository;
import com.echoarchive.discoveryintelligence.domain.port.RecommendationCandidateProvider;
import com.echoarchive.search.domain.model.SearchMode;
import com.echoarchive.search.domain.service.HybridSearchService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SemanticCandidateProvider implements RecommendationCandidateProvider {

    private final SearchBackedCandidateSupport support;

    public SemanticCandidateProvider(
        HybridSearchService hybridSearchService,
        DiscoveryIntelligenceRepository repository
    ) {
        this.support = new SearchBackedCandidateSupport(hybridSearchService, repository);
    }

    @Override
    public String providerName() {
        return "semantic-vector-provider";
    }

    @Override
    public List<RecommendationCandidate> generateCandidates(RecommendationRequest request, DiscoveryProfile profile) {
        return support.fetchSearchCandidates(request, profile, SearchMode.SEMANTIC, true);
    }
}
