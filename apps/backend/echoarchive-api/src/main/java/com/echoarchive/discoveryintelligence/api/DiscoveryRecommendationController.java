package com.echoarchive.discoveryintelligence.api;

import com.echoarchive.discoveryintelligence.api.dto.DiscoveryIntelligenceDtos.*;
import com.echoarchive.discoveryintelligence.application.personalization.DiscoveryProfileService;
import com.echoarchive.discoveryintelligence.application.recommendation.RecommendationService;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceAuthorizationPort;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceRepository;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/discovery-intelligence")
public class DiscoveryRecommendationController {

    private final RecommendationService recommendationService;
    private final DiscoveryProfileService profileService;
    private final DiscoveryIntelligenceAuthorizationPort authorizationPort;
    private final DiscoveryIntelligenceRepository repository;

    public DiscoveryRecommendationController(
        RecommendationService recommendationService,
        DiscoveryProfileService profileService,
        DiscoveryIntelligenceAuthorizationPort authorizationPort,
        DiscoveryIntelligenceRepository repository
    ) {
        this.recommendationService = recommendationService;
        this.profileService = profileService;
        this.authorizationPort = authorizationPort;
        this.repository = repository;
    }

    @GetMapping("/home")
    public ResponseEntity<DiscoveryHomeResponse> getDiscoveryHome(
        @CurrentUser UUID userId,
        Authentication auth,
        @RequestParam(required = false) UUID contextRecordId
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(recommendationService.getDiscoveryHome(userId, admin, contextRecordId));
    }

    @GetMapping("/public/home")
    public ResponseEntity<DiscoveryHomeResponse> getPublicDiscoveryHome(
        @RequestParam(required = false) UUID contextRecordId
    ) {
        return ResponseEntity.ok(recommendationService.getDiscoveryHome(null, false, contextRecordId));
    }

    @PostMapping("/recommendations")
    public ResponseEntity<RecommendationResponse> recommend(
        @CurrentUser UUID userId,
        Authentication auth,
        @Valid @RequestBody RecommendQueryRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        return ResponseEntity.ok(recommendationService.recommend(toDomainRequest(userId, admin, req)));
    }

    @PostMapping("/public/recommendations")
    public ResponseEntity<RecommendationResponse> recommendPublic(
        @Valid @RequestBody RecommendQueryRequest req
    ) {
        return ResponseEntity.ok(recommendationService.recommend(toDomainRequest(null, false, req)));
    }

    @PostMapping("/feedback")
    public ResponseEntity<RecommendationFeedback> submitFeedback(
        @CurrentUser UUID userId,
        Authentication auth,
        @Valid @RequestBody SubmitFeedbackRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        RecommendationFeedback saved = profileService.submitFeedback(
            userId, admin, req.recommendationItemId(), req.archiveRecordId(),
            req.recommendationCategory(), req.feedbackType(), req.comment()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping("/admin/weights")
    public ResponseEntity<RankingWeights> getActiveWeights(
        @CurrentUser UUID userId,
        Authentication auth
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        authorizationPort.assertPermission(userId, null, "discovery_intelligence.admin.manage", admin);
        return ResponseEntity.ok(recommendationService.getActiveWeights());
    }

    @PutMapping("/admin/weights")
    public ResponseEntity<RankingWeights> updateWeights(
        @CurrentUser UUID userId,
        Authentication auth,
        @Valid @RequestBody UpdateRankingWeightsRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        RankingWeights updated = recommendationService.updateWeights(
            userId, admin,
            new RankingWeights(
                req.configName() != null ? req.configName() : "default-v1",
                req.semanticWeight(),
                req.relationshipWeight(),
                req.languageWeight(),
                req.periodWeight(),
                req.categoryWeight(),
                req.geographicWeight(),
                req.maxSameCollection(),
                req.enabled()
            )
        );
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/admin/metrics")
    public ResponseEntity<DiscoveryIntelligenceMetrics> getMetrics(
        @CurrentUser UUID userId,
        Authentication auth
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        authorizationPort.assertPermission(userId, null, "discovery_intelligence.admin.manage", admin);
        return ResponseEntity.ok(repository.getMetrics());
    }

    private RecommendationRequest toDomainRequest(UUID userId, boolean admin, RecommendQueryRequest req) {
        return new RecommendationRequest(
            userId,
            admin,
            req.contextRecordId(),
            req.queryText(),
            req.category(),
            req.preferredLanguages(),
            req.preferredRegions(),
            req.categoryIds(),
            req.historicalPeriodIds(),
            req.organizationId(),
            req.crossLanguage(),
            req.limit() != null ? req.limit() : 10
        );
    }
}
