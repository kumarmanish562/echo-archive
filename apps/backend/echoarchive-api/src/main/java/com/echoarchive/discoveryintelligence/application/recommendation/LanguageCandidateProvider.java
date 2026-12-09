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
 * Generates language-compatible and dialect-preserving recommendations without flattening dialects.
 */
@Component
public class LanguageCandidateProvider implements RecommendationCandidateProvider {

    private final DiscoveryIntelligenceRepository repository;

    public LanguageCandidateProvider(DiscoveryIntelligenceRepository repository) {
        this.repository = repository;
    }

    @Override
    public String providerName() {
        return "language-compatibility-provider";
    }

    @Override
    public List<RecommendationCandidate> generateCandidates(RecommendationRequest request, DiscoveryProfile profile) {
        Set<String> langs = new LinkedHashSet<>();
        if (request.preferredLanguages() != null) {
            langs.addAll(request.preferredLanguages());
        }
        if (profile != null && profile.personalizationEnabled() && profile.preferredLanguages() != null) {
            langs.addAll(profile.preferredLanguages());
        }
        if (request.contextRecordId() != null) {
            repository.findArchiveRecordMetadata(request.contextRecordId())
                .map(ArchiveCandidateMetadata::originalLanguage)
                .filter(l -> l != null && !l.isBlank())
                .ifPresent(langs::add);
        }
        if (langs.isEmpty()) {
            return List.of();
        }
        List<ArchiveCandidateMetadata> matches = repository.findRelatedByLanguage(
            List.copyOf(langs), request.contextRecordId(), Math.max(12, request.limit() * 2)
        );
        List<RecommendationCandidate> out = new ArrayList<>();
        for (ArchiveCandidateMetadata meta : matches) {
            EvidenceRef ref = new EvidenceRef(meta.archiveRecordId(), "ARCHIVE_METADATA", "language:" + meta.originalLanguage(), null, null, null);
            String label = meta.dialect() != null && !meta.dialect().isBlank()
                ? meta.originalLanguage() + " (" + meta.dialect() + ")"
                : meta.originalLanguage();
            CandidateSignal signal = new CandidateSignal(
                "LANGUAGE_COMPATIBILITY",
                0.75,
                "Preserved in language/dialect: " + label,
                List.of(ref)
            );
            out.add(new RecommendationCandidate(
                meta, 0.0, 0.0, 0.75, 0.0, 0.0, 0.0,
                "ARCHIVE_METADATA", null, null, List.of(signal), List.of(ref)
            ));
        }
        return out;
    }
}
