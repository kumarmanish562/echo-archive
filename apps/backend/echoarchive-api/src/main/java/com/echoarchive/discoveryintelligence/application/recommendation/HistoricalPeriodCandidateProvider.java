package com.echoarchive.discoveryintelligence.application.recommendation;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceRepository;
import com.echoarchive.discoveryintelligence.domain.port.RecommendationCandidateProvider;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Generates candidate recommendations matching historical periods or cultural archive categories.
 */
@Component
public class HistoricalPeriodCandidateProvider implements RecommendationCandidateProvider {

    private final DiscoveryIntelligenceRepository repository;

    public HistoricalPeriodCandidateProvider(DiscoveryIntelligenceRepository repository) {
        this.repository = repository;
    }

    @Override
    public String providerName() {
        return "historical-period-and-category-provider";
    }

    @Override
    public List<RecommendationCandidate> generateCandidates(RecommendationRequest request, DiscoveryProfile profile) {
        Set<UUID> periodIds = new LinkedHashSet<>();
        Set<UUID> categoryIds = new LinkedHashSet<>();

        if (request.historicalPeriodIds() != null) {
            periodIds.addAll(request.historicalPeriodIds());
        }
        if (profile != null && profile.personalizationEnabled() && profile.historicalPeriodIds() != null) {
            periodIds.addAll(profile.historicalPeriodIds());
        }
        if (request.categoryIds() != null) {
            categoryIds.addAll(request.categoryIds());
        }

        if (request.contextRecordId() != null) {
            repository.findArchiveRecordMetadata(request.contextRecordId()).ifPresent(ctx -> {
                if (ctx.historicalPeriodId() != null) {
                    periodIds.add(ctx.historicalPeriodId());
                }
                if (ctx.categoryId() != null) {
                    categoryIds.add(ctx.categoryId());
                }
            });
        }

        List<RecommendationCandidate> out = new ArrayList<>();
        int fetchLimit = Math.max(12, request.limit() * 2);

        if (!periodIds.isEmpty()) {
            for (ArchiveCandidateMetadata meta : repository.findRelatedByHistoricalPeriods(List.copyOf(periodIds), request.contextRecordId(), fetchLimit)) {
                EvidenceRef ref = new EvidenceRef(meta.archiveRecordId(), "ARCHIVE_METADATA", "period:" + meta.historicalPeriodId(), null, null, null);
                String periodLabel = meta.historicalPeriodName() != null ? meta.historicalPeriodName() : "documented historical period";
                CandidateSignal signal = new CandidateSignal(
                    "SAME_HISTORICAL_PERIOD",
                    0.80,
                    "Documented in shared historical period: " + periodLabel,
                    List.of(ref)
                );
                out.add(new RecommendationCandidate(
                    meta, 0.0, 0.0, 0.0, 0.80, 0.0, 0.0,
                    "ARCHIVE_METADATA", null, null, List.of(signal), List.of(ref)
                ));
            }
        }

        if (!categoryIds.isEmpty()) {
            for (ArchiveCandidateMetadata meta : repository.findRelatedByCategories(List.copyOf(categoryIds), request.contextRecordId(), fetchLimit)) {
                EvidenceRef ref = new EvidenceRef(meta.archiveRecordId(), "ARCHIVE_METADATA", "category:" + meta.categoryId(), null, null, null);
                String catLabel = meta.categoryName() != null ? meta.categoryName() : "cultural category";
                CandidateSignal signal = new CandidateSignal(
                    "SAME_CULTURAL_CATEGORY",
                    0.72,
                    "Shares cultural archive category: " + catLabel,
                    List.of(ref)
                );
                out.add(new RecommendationCandidate(
                    meta, 0.0, 0.0, 0.0, 0.0, 0.72, 0.0,
                    "ARCHIVE_METADATA", null, null, List.of(signal), List.of(ref)
                ));
            }
        }
        return out;
    }
}
