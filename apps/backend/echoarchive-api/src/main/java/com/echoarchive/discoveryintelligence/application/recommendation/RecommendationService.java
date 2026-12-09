package com.echoarchive.discoveryintelligence.application.recommendation;

import com.echoarchive.discoveryintelligence.config.DiscoveryIntelligenceProperties;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.RecommendationCategory;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import com.echoarchive.discoveryintelligence.domain.port.*;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * End-to-end hybrid recommendation orchestrator:
 * 1. Validates user & respects personalization opt-out
 * 2. Gathers candidates across modular providers
 * 3. Strictly enforces live backend authorization & AI indexing consent BEFORE ranking
 * 4. Ranks deterministically with configurable weights & collection diversity caps
 * 5. Produces evidence-backed structured explanations & persists audit metadata (without sensitive text)
 */
@Service
public class RecommendationService {

    private final List<RecommendationCandidateProvider> candidateProviders;
    private final RecommendationRanker ranker;
    private final RecommendationExplainer explainer;
    private final DiscoveryIntelligenceRepository repository;
    private final DiscoveryIntelligenceAuthorizationPort authorizationPort;
    private final DiscoveryIntelligenceProperties properties;
    private final DiscoveryIntelligenceCachePort cachePort;

    public RecommendationService(
        List<RecommendationCandidateProvider> candidateProviders,
        RecommendationRanker ranker,
        RecommendationExplainer explainer,
        DiscoveryIntelligenceRepository repository,
        DiscoveryIntelligenceAuthorizationPort authorizationPort,
        DiscoveryIntelligenceProperties properties,
        DiscoveryIntelligenceCachePort cachePort
    ) {
        this.candidateProviders = candidateProviders;
        this.ranker = ranker;
        this.explainer = explainer;
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.properties = properties;
        this.cachePort = cachePort;
    }

    public RecommendationResponse recommend(RecommendationRequest rawRequest) {
        long startNs = System.nanoTime();
        if (rawRequest.userId() != null) {
            authorizationPort.assertUserActive(rawRequest.userId());
        }
        if (rawRequest.contextRecordId() != null
            && !authorizationPort.isRecordViewable(rawRequest.userId(), rawRequest.contextRecordId(), rawRequest.platformAdmin())) {
            throw new org.springframework.security.access.AccessDeniedException(
                "Not authorized to view context archive record: " + rawRequest.contextRecordId()
            );
        }

        int cappedLimit = Math.min(properties.getMaxRecommendations(), Math.max(1, rawRequest.limit()));
        DiscoveryProfile profile = resolveEffectiveProfile(rawRequest.userId());
        boolean personalized = profile != null && profile.personalizationEnabled();

        // Contextual/anonymous fallback when no user profile or anonymous visitor
        RecommendationRequest request = new RecommendationRequest(
            rawRequest.userId(),
            rawRequest.platformAdmin(),
            rawRequest.contextRecordId(),
            rawRequest.queryText(),
            rawRequest.category(),
            rawRequest.preferredLanguages(),
            rawRequest.preferredRegions(),
            rawRequest.categoryIds(),
            rawRequest.historicalPeriodIds(),
            rawRequest.organizationId(),
            rawRequest.crossLanguage(),
            cappedLimit
        );

        String cacheKey = buildCacheKey(request, personalized);
        if (properties.getCache().isEnabled()) {
            Optional<RecommendationResponse> cached = cachePort.get(cacheKey, RecommendationResponse.class);
            if (cached.isPresent()) {
                return cached.get();
            }
        }

        List<RecommendationCandidate> gathered = new ArrayList<>();
        for (RecommendationCandidateProvider provider : candidateProviders) {
            List<RecommendationCandidate> batch = provider.generateCandidates(request, personalized ? profile : null);
            if (batch != null && !batch.isEmpty()) {
                gathered.addAll(batch);
            }
        }

        // Anonymous or cold-start fallback to curated recent public archive records
        if (gathered.isEmpty()) {
            for (ArchiveCandidateMetadata meta : repository.findRecentlyPublishedPublic(cappedLimit)) {
                if (meta.archiveRecordId().equals(request.contextRecordId())) {
                    continue;
                }
                EvidenceRef ref = new EvidenceRef(meta.archiveRecordId(), "ARCHIVE_METADATA", "recently-published", null, null, null);
                CandidateSignal sig = new CandidateSignal(
                    "RECENTLY_ADDED",
                    0.50,
                    "Recently published public cultural heritage record.",
                    List.of(ref)
                );
                gathered.add(new RecommendationCandidate(
                    meta, 0.25, 0.0, 0.15, 0.0, 0.0, 0.0,
                    "ARCHIVE_METADATA", null, null, List.of(sig), List.of(ref)
                ));
            }
        }

        // Strict live permission & AI indexing filtering BEFORE ranking and output
        Map<UUID, Boolean> accessCache = new HashMap<>();
        List<RecommendationCandidate> authorizedCandidates = gathered.stream()
            .filter(c -> c.record() != null && c.record().archiveRecordId() != null)
            .filter(c -> !c.record().archiveRecordId().equals(request.contextRecordId()))
            .filter(c -> request.organizationId() == null || request.organizationId().equals(c.record().organizationId()))
            .filter(c -> accessCache.computeIfAbsent(
                c.record().archiveRecordId(),
                id -> authorizationPort.isRecordDiscoverableForAi(request.userId(), id, request.platformAdmin())
            ))
            .map(c -> filterCandidateEvidence(c, request.userId(), request.platformAdmin(), accessCache))
            .toList();

        RankingWeights weights = resolveWeights();
        List<RecommendationCandidate> ranked = ranker.rank(authorizedCandidates, weights, cappedLimit);

        UUID runId = UUID.randomUUID();
        List<Recommendation> recommendations = new ArrayList<>(ranked.size());
        for (RecommendationCandidate candidate : ranked) {
            recommendations.add(explainer.explain(
                UUID.randomUUID(),
                candidate,
                weights,
                request.category(),
                request.crossLanguage()
            ));
        }

        long latencyMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
        RecommendationCategory effectiveCategory = request.category() != null
            ? request.category()
            : (request.crossLanguage() ? RecommendationCategory.CROSS_LANGUAGE : RecommendationCategory.PERSONALIZED);

        if (request.userId() != null) {
            repository.saveRecommendationRun(
                runId,
                request.userId(),
                request.contextRecordId(),
                effectiveCategory,
                weights.configName(),
                authorizedCandidates.size(),
                recommendations.size(),
                latencyMs,
                personalized,
                recommendations
            );
        }

        String emptyReason = recommendations.isEmpty()
            ? "No authorized cultural heritage records matched the current discovery filters."
            : null;

        RecommendationResponse response = new RecommendationResponse(
            runId,
            effectiveCategory,
            personalized,
            request.crossLanguage(),
            weights.configName(),
            latencyMs,
            authorizedCandidates.size(),
            recommendations,
            emptyReason
        );

        if (properties.getCache().isEnabled() && request.userId() == null) {
            cachePort.put(cacheKey, response);
        }
        return response;
    }

    public DiscoveryHomeResponse getDiscoveryHome(UUID userId, boolean platformAdmin, UUID contextRecordId) {
        if (userId != null) {
            authorizationPort.assertUserActive(userId);
        }
        DiscoveryProfile profile = userId != null
            ? repository.findDiscoveryProfile(userId).orElse(DiscoveryProfile.defaultFor(userId))
            : DiscoveryProfile.defaultFor(null);

        RecommendationResponse personalized = recommend(new RecommendationRequest(
            userId, platformAdmin, contextRecordId, null, RecommendationCategory.PERSONALIZED,
            profile.preferredLanguages(), profile.preferredRegions(), List.of(), profile.historicalPeriodIds(), null, false, 6
        ));

        RecommendationResponse related = contextRecordId != null
            ? recommend(new RecommendationRequest(
                userId, platformAdmin, contextRecordId, null, RecommendationCategory.RELATED_RECORDS,
                List.of(), List.of(), List.of(), List.of(), null, false, 6
            ))
            : new RecommendationResponse(UUID.randomUUID(), RecommendationCategory.RELATED_RECORDS, false, false, "default-v1", 0, 0, List.of(), null);

        RecommendationResponse crossLanguage = recommend(new RecommendationRequest(
            userId, platformAdmin, contextRecordId, null, RecommendationCategory.CROSS_LANGUAGE,
            profile.preferredLanguages(), List.of(), List.of(), List.of(), null, true, 6
        ));

        List<Recommendation> recentPublic = repository.findRecentlyPublishedPublic(6).stream()
            .filter(m -> authorizationPort.isRecordDiscoverableForAi(userId, m.archiveRecordId(), platformAdmin))
            .map(m -> explainer.explain(
                UUID.randomUUID(),
                new RecommendationCandidate(
                    m, 0.25, 0.0, 0.15, 0.0, 0.0, 0.0,
                    "ARCHIVE_METADATA", null, null,
                    List.of(new CandidateSignal("RECENTLY_ADDED", 0.5, "Recently added public cultural heritage record.",
                        List.of(new EvidenceRef(m.archiveRecordId(), "ARCHIVE_METADATA", "recent-public", null, null, null)))),
                    List.of(new EvidenceRef(m.archiveRecordId(), "ARCHIVE_METADATA", "recent-public", null, null, null))
                ),
                resolveWeights(),
                RecommendationCategory.RECENTLY_ADDED,
                false
            ))
            .toList();

        List<ResearchPathwaySummary> pathways = repository.findVisibleResearchPathways(userId, platformAdmin, 8);

        return new DiscoveryHomeResponse(
            profile,
            personalized.recommendations(),
            related.recommendations(),
            crossLanguage.recommendations(),
            personalized.recommendations().stream()
                .filter(r -> r.reasons().stream().anyMatch(rs -> "SAME_REGION".equals(rs.type())))
                .toList(),
            personalized.recommendations().stream()
                .filter(r -> r.reasons().stream().anyMatch(rs -> "SAME_HISTORICAL_PERIOD".equals(rs.type())))
                .toList(),
            recentPublic,
            pathways
        );
    }

    public RankingWeights getActiveWeights() {
        return resolveWeights();
    }

    public RankingWeights updateWeights(UUID userId, boolean platformAdmin, RankingWeights updated) {
        authorizationPort.assertPermission(userId, null, "discovery_intelligence.admin.manage", platformAdmin);
        validateWeights(updated);
        RankingWeights saved = repository.saveRankingWeights(updated, userId);
        cachePort.invalidatePrefix("rec:");
        return saved;
    }

    private void validateWeights(RankingWeights w) {
        if (w.semanticWeight() < 0 || w.relationshipWeight() < 0 || w.languageWeight() < 0
            || w.periodWeight() < 0 || w.categoryWeight() < 0 || w.geographicWeight() < 0) {
            throw new IllegalArgumentException("Ranking weights must be non-negative");
        }
        double sum = w.semanticWeight() + w.relationshipWeight() + w.languageWeight()
            + w.periodWeight() + w.categoryWeight() + w.geographicWeight();
        if (sum <= 0.0) {
            throw new IllegalArgumentException("At least one ranking weight must be greater than zero");
        }
        if (w.maxSameCollection() < 1 || w.maxSameCollection() > 20) {
            throw new IllegalArgumentException("maxSameCollection must be between 1 and 20");
        }
    }

    private RankingWeights resolveWeights() {
        try {
            RankingWeights dbWeights = repository.findActiveRankingWeights();
            if (dbWeights != null && dbWeights.enabled()) {
                return dbWeights;
            }
        } catch (RuntimeException ignored) {
            // Fall back cleanly to configured properties if table has no active override yet
        }
        var cfg = properties.getWeights();
        return new RankingWeights(
            "configured-default",
            cfg.getSemantic(),
            cfg.getRelationship(),
            cfg.getLanguage(),
            cfg.getPeriod(),
            cfg.getCategory(),
            cfg.getGeographic(),
            properties.getMaxSameCollection(),
            true
        );
    }

    private DiscoveryProfile resolveEffectiveProfile(UUID userId) {
        if (userId == null) {
            return null;
        }
        return repository.findDiscoveryProfile(userId)
            .filter(DiscoveryProfile::personalizationEnabled)
            .orElse(null);
    }

    private RecommendationCandidate filterCandidateEvidence(
        RecommendationCandidate candidate,
        UUID userId,
        boolean platformAdmin,
        Map<UUID, Boolean> accessCache
    ) {
        List<EvidenceRef> permittedEvidence = candidate.evidence().stream()
            .filter(ev -> ev.sourceRecordId() == null || accessCache.computeIfAbsent(
                ev.sourceRecordId(),
                id -> authorizationPort.isRecordViewable(userId, id, platformAdmin)
            ))
            .toList();
        return new RecommendationCandidate(
            candidate.record(),
            candidate.semanticScore(),
            candidate.relationshipScore(),
            candidate.languageScore(),
            candidate.periodScore(),
            candidate.categoryScore(),
            candidate.geographicScore(),
            candidate.matchedSourceType(),
            candidate.embeddingModel(),
            candidate.embeddingModelVersion(),
            candidate.signals(),
            permittedEvidence
        );
    }

    private String buildCacheKey(RecommendationRequest req, boolean personalized) {
        return "rec:" + (req.userId() != null ? "auth" : "anon")
            + ":" + req.contextRecordId()
            + ":" + req.category()
            + ":" + req.crossLanguage()
            + ":" + personalized
            + ":" + req.limit();
    }
}
