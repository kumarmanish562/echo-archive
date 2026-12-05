package com.echoarchive.ai.api;

import com.echoarchive.ai.config.AiProperties;
import com.echoarchive.ai.domain.model.AiEvaluationRun;
import com.echoarchive.ai.domain.model.AiResourceNotFoundException;
import com.echoarchive.ai.domain.port.AiAuthorizationPort;
import com.echoarchive.ai.domain.port.AiRepository;
import com.echoarchive.ai.infrastructure.evaluation.RagEvaluationService;
import com.echoarchive.ai.infrastructure.llm.LlmProviderRegistry;
import com.echoarchive.shared.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/ai")
public class AiAdminController {

    private final AiAuthorizationPort authorizationPort;
    private final LlmProviderRegistry providerRegistry;
    private final AiRepository repository;
    private final AiProperties properties;
    private final RagEvaluationService evaluationService;

    public AiAdminController(
        AiAuthorizationPort authorizationPort,
        LlmProviderRegistry providerRegistry,
        AiRepository repository,
        AiProperties properties,
        RagEvaluationService evaluationService
    ) {
        this.authorizationPort = authorizationPort;
        this.providerRegistry = providerRegistry;
        this.repository = repository;
        this.properties = properties;
        this.evaluationService = evaluationService;
    }

    @GetMapping("/health")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> health(
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestParam(required = false) UUID organizationId
    ) {
        authorizationPort.assertCanAdministerAi(userId, organizationId, authorizationPort.isPlatformAdmin(authentication));
        var active = providerRegistry.activeProvider().metadata();
        return ResponseEntity.ok(Map.of(
            "enabled", properties.isEnabled(),
            "activeProvider", active.providerId(),
            "modelName", active.modelName(),
            "providers", providerRegistry.healthSnapshot()
        ));
    }

    @GetMapping("/metrics")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> metrics(
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestParam(required = false) UUID organizationId
    ) {
        authorizationPort.assertCanAdministerAi(userId, organizationId, authorizationPort.isPlatformAdmin(authentication));
        return ResponseEntity.ok(repository.aggregateMetrics());
    }

    /**
     * Returns safe non-secret configuration state (never exposes internal system prompts, keys, or credentials).
     */
    @GetMapping("/configuration")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> configuration(
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestParam(required = false) UUID organizationId
    ) {
        authorizationPort.assertCanAdministerAi(userId, organizationId, authorizationPort.isPlatformAdmin(authentication));
        var cfg = new java.util.LinkedHashMap<String, Object>();
        cfg.put("enabled", properties.isEnabled());
        cfg.put("provider", properties.getProvider());
        cfg.put("model", properties.getModel());
        cfg.put("promptVersion", properties.getPromptVersion());
        cfg.put("maxQuestionLength", properties.getMaxQuestionLength());
        cfg.put("maxEvidenceItems", properties.getMaxEvidenceItems());
        cfg.put("maxContextTokens", properties.getMaxContextTokens());
        cfg.put("citationValidationEnabled", properties.isCitationValidationEnabled());
        cfg.put("requireGroundedAnswers", properties.isRequireGroundedAnswers());
        cfg.put("streamingEnabled", properties.isStreamingEnabled());
        cfg.put("supportedLanguages", properties.supportedLanguageSet());
        return ResponseEntity.ok(cfg);
    }

    @GetMapping("/evaluations")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<AiEvaluationRun>> listEvaluations(
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestParam(required = false) UUID organizationId,
        @RequestParam(defaultValue = "20") int limit
    ) {
        authorizationPort.assertCanAdministerAi(userId, organizationId, authorizationPort.isPlatformAdmin(authentication));
        return ResponseEntity.ok(repository.listEvaluationRuns(limit));
    }

    @PostMapping("/evaluations")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AiEvaluationRun> triggerEvaluation(
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestParam(required = false) UUID organizationId
    ) {
        authorizationPort.assertCanAdministerAi(userId, organizationId, authorizationPort.isPlatformAdmin(authentication));
        return ResponseEntity.ok(evaluationService.runAndPersistEvaluation(userId, true));
    }

    @GetMapping("/evaluations/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AiEvaluationRun> getEvaluation(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestParam(required = false) UUID organizationId
    ) {
        authorizationPort.assertCanAdministerAi(userId, organizationId, authorizationPort.isPlatformAdmin(authentication));
        return ResponseEntity.ok(repository.findEvaluationRunById(id)
            .orElseThrow(() -> new AiResourceNotFoundException("Evaluation run not found: " + id)));
    }
}
