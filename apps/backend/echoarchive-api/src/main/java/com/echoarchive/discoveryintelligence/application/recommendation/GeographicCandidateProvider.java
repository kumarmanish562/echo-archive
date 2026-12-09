package com.echoarchive.discoveryintelligence.application.recommendation;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceRepository;
import com.echoarchive.discoveryintelligence.domain.port.RecommendationCandidateProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Finds related heritage records matching explicit or contextual geographic regions.
 */
@Component
public class GeographicCandidateProvider implements RecommendationCandidateProvider {

    private final DiscoveryIntelligenceRepository repository;

    public GeographicCandidateProvider(DiscoveryIntelligenceRepository repository) {
        this.repository = repository;
    }

    @Override
    public String providerName() {
        return "geographic-region-provider";
    }

    @Override
    public List<RecommendationCandidate> generateCandidates(RecommendationRequest request, DiscoveryProfile profile) {
        Set<String> regions = new LinkedHashSet<>();
        if (request.preferredRegions() != null) {
            regions.addAll(request.preferredRegions());
        }
        if (profile != null && profile.personalizationEnabled() && profile.preferredRegions() != null) {
            regions.addAll(profile.preferredRegions());
        }
        if (request.contextRecordId() != null) {
            repository.findArchiveRecordMetadata(request.contextRecordId())
                .map(ArchiveCandidateMetadata::region)
                .filter(r -> r != null && !r.isBlank())
                .ifPresent(regions::add);
        }
        if (regions.isEmpty()) {
            return List.of();
        }
        List<ArchiveCandidateMetadata> matches = repository.findRelatedByRegions(
            List.copyOf(regions), request.contextRecordId(), Math.max(12, request.limit() * 2)
        );
        List<RecommendationCandidate> out = new ArrayList<>();
        for (ArchiveCandidateMetadata meta : matches) {
            EvidenceRef ref = new EvidenceRef(meta.archiveRecordId(), "ARCHIVE_METADATA", "region:" + meta.region(), null, null, null);
            CandidateSignal signal = new CandidateSignal(
                "SAME_REGION",
                0.78,
                "Associated with documented region: " + meta.region(),
                List.of(ref)
            );
            out.add(new RecommendationCandidate(
                meta, 0.0, 0.0, 0.0, 0.0, 0.0, 0.78,
                "ARCHIVE_METADATA", null, null, List.of(signal), List.of(ref)
            ));
        }
        return out;
    }
}
