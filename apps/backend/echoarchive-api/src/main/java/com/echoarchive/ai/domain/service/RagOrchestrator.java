package com.echoarchive.ai.domain.service;

import com.echoarchive.ai.config.AiProperties;
import com.echoarchive.ai.domain.model.*;
import com.echoarchive.ai.domain.port.*;
import com.echoarchive.ai.domain.port.RagRetrievalPort.RetrievalFilter;
import com.echoarchive.ai.domain.port.RagRetrievalPort.RetrievalOutcome;
import com.echoarchive.ai.domain.service.CitationValidationService.ValidationResult;
import com.echoarchive.ai.infrastructure.llm.LlmProviderRegistry;
import com.echoarchive.ai.infrastructure.llm.SensitiveDataRedactor;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

/**
 * Core Phase 10 RAG Orchestrator implementing the 12-step grounded answering workflow:
 * Validate -> Rate Limit -> Understand -> Phase 09 Retrieve -> Select Evidence -> Sufficiency ->
 * Assemble Context -> Generate Structured JSON -> Validate Citations & Claims -> Persist -> Return.
 */
@Service
public class RagOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(RagOrchestrator.class);

    private final AiProperties properties;
    private final AiAuthorizationPort authorizationPort;
    private final AiRateLimiter rateLimiter;
    private final AiRepository repository;
    private final AiConversationService conversationService;
    private final QuestionUnderstandingProvider understandingProvider;
    private final RagRetrievalPort ragRetrievalPort;
    private final EvidenceSelectionService evidenceSelectionService;
    private final EvidenceSufficiencyService evidenceSufficiencyService;
    private final ContextAssembler contextAssembler;
    private final PromptTemplateRegistry promptRegistry;
    private final LlmProviderRegistry llmProviderRegistry;
    private final CitationValidationService citationValidationService;
    private final SensitiveDataRedactor redactor;
    private final MeterRegistry meterRegistry;

    public RagOrchestrator(
        AiProperties properties,
        AiAuthorizationPort authorizationPort,
        AiRateLimiter rateLimiter,
        AiRepository repository,
        AiConversationService conversationService,
        QuestionUnderstandingProvider understandingProvider,
        RagRetrievalPort ragRetrievalPort,
        EvidenceSelectionService evidenceSelectionService,
        EvidenceSufficiencyService evidenceSufficiencyService,
        ContextAssembler contextAssembler,
        PromptTemplateRegistry promptRegistry,
        LlmProviderRegistry llmProviderRegistry,
        CitationValidationService citationValidationService,
        SensitiveDataRedactor redactor,
        MeterRegistry meterRegistry
    ) {
        this.properties = properties;
        this.authorizationPort = authorizationPort;
        this.rateLimiter = rateLimiter;
        this.repository = repository;
        this.conversationService = conversationService;
        this.understandingProvider = understandingProvider;
        this.ragRetrievalPort = ragRetrievalPort;
        this.evidenceSelectionService = evidenceSelectionService;
        this.evidenceSufficiencyService = evidenceSufficiencyService;
        this.contextAssembler = contextAssembler;
        this.promptRegistry = promptRegistry;
        this.llmProviderRegistry = llmProviderRegistry;
        this.citationValidationService = citationValidationService;
        this.redactor = redactor;
        this.meterRegistry = meterRegistry;
    }

    @Transactional
    public AiAnswer askQuestion(
        UUID conversationId,
        UUID userId,
        boolean isPlatformAdmin,
        String rawQuestion,
        String requestedResponseLanguage,
        RetrievalFilter filter,
        String idempotencyKey,
        String correlationId
    ) {
        long totalStartNs = System.nanoTime();
        String corrId = (correlationId == null || correlationId.isBlank()) ? UUID.randomUUID().toString() : correlationId;

        authorizationPort.assertUserActive(userId);
        String question = validateQuestion(rawQuestion);
        String responseLanguage = validateResponseLanguage(requestedResponseLanguage);

        Conversation conversation = resolveOrCreateConversation(conversationId, userId, isPlatformAdmin, question, responseLanguage, filter);

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Optional<Message> existingReply = repository.findAssistantReplyByIdempotencyKey(conversation.id(), idempotencyKey.trim());
            if (existingReply.isPresent()) {
                log.info("Returning idempotent AI reply [conversationId={}, key={}]", conversation.id(), idempotencyKey);
                return conversationService.getMessageAnswerDetail(existingReply.get().id(), userId);
            }
        }

        UUID effectiveOrgId = (filter != null && filter.organizationId() != null)
            ? filter.organizationId()
            : conversation.organizationId();
        if (effectiveOrgId != null && !authorizationPort.hasAiPermissionForOrganization(userId, effectiveOrgId, isPlatformAdmin)) {
            incrementCounter("echo.ai.requests.rejected", "reason", "auth");
            throw new AccessDeniedException("User lacks permission for AI discovery in organization " + effectiveOrgId);
        }
        rateLimiter.checkAndConsume(userId, effectiveOrgId);

        List<Message> recentHistory = repository.listConversationMessages(conversation.id(), properties.getConversationHistoryLimit());
        String historySummary = summarizeHistory(recentHistory);

        QuestionUnderstanding understanding = understandingProvider.understand(question, historySummary);
        String finalLanguage = requestedResponseLanguage != null && !requestedResponseLanguage.isBlank()
            ? responseLanguage
            : (properties.supportedLanguageSet().contains(understanding.detectedLanguage()) ? understanding.detectedLanguage() : "en");

        // Persist user question early (within transaction; duplicate key safely prevented)
        Message userMessage = repository.saveMessage(new Message(
            UUID.randomUUID(),
            conversation.id(),
            null,
            MessageRole.USER,
            question,
            understanding.detectedLanguage(),
            null,
            null,
            null,
            null,
            Map.of(),
            idempotencyKey == null || idempotencyKey.isBlank() ? null : idempotencyKey.trim(),
            List.of(),
            List.of(),
            false,
            corrId,
            Instant.now()
        ));

        RetrievalFilter effectiveFilter = filter != null ? filter : RetrievalFilter.empty();
        long retrievalStartNs = System.nanoTime();
        RetrievalOutcome outcome = understanding.needsRetrieval()
            ? ragRetrievalPort.retrieve(
                understanding.searchQueries(),
                effectiveFilter,
                userId,
                isPlatformAdmin,
                Math.max(12, properties.getMaxEvidenceItems() * 3)
            )
            : new RetrievalOutcome(List.of(), false);

        List<Evidence> selectedEvidence = evidenceSelectionService.select(outcome.candidates(), userId, isPlatformAdmin);
        EvidenceSufficiency sufficiency = evidenceSufficiencyService.assess(understanding, selectedEvidence, outcome.restrictedSourcesFiltered());
        long retrievalMs = (System.nanoTime() - retrievalStartNs) / 1_000_000L;

        String context = contextAssembler.assemble(question, finalLanguage, recentHistory, selectedEvidence, sufficiency);
        String promptVersion = properties.getPromptVersion();
        String systemPrompt = promptRegistry.renderAnswerSystemPrompt(promptVersion, finalLanguage);

        LlmProvider provider = llmProviderRegistry.activeProvider();
        LlmRequest llmRequest = new LlmRequest(
            systemPrompt, context, question, finalLanguage, promptVersion,
            properties.getMaxOutputTokens(), selectedEvidence, sufficiency, corrId
        );

        long generationMs = 0L;
        LlmResponse llmResponse;
        try {
            long genStartNs = System.nanoTime();
            if (sufficiency.status() == EvidenceSufficiency.Status.INSUFFICIENT
                || sufficiency.status() == EvidenceSufficiency.Status.RESTRICTED) {
                llmResponse = deterministicAbstention(sufficiency, finalLanguage);
            } else {
                llmResponse = provider.generate(llmRequest);
            }
            generationMs = (System.nanoTime() - genStartNs) / 1_000_000L;
        } catch (AiProviderException ex) {
            incrementCounter("echo.ai.provider.errors", "code", ex.getErrorCode());
            recordGenerationEvent(conversation.id(), null, userId, effectiveOrgId, provider.metadata(),
                promptVersion, retrievalMs, 0L, 0L, 0, 0, selectedEvidence.size(), "FAILED", ex.getErrorCode(), corrId);
            throw ex;
        }

        long valStartNs = System.nanoTime();
        ValidationResult validation = citationValidationService.validate(
            llmResponse, selectedEvidence, sufficiency, userId, isPlatformAdmin
        );
        long validationMs = (System.nanoTime() - valStartNs) / 1_000_000L;

        List<String> combinedLimitations = new ArrayList<>();
        if (llmResponse.limitations() != null) combinedLimitations.addAll(llmResponse.limitations());
        if (validation.warnings() != null && !validation.warnings().isEmpty()) combinedLimitations.addAll(validation.warnings());
        boolean translatedAnswer = selectedEvidence.stream().anyMatch(Evidence::translatedSource)
            || !finalLanguage.equalsIgnoreCase(understanding.detectedLanguage());

        String finalAnswerText = enforceAbstentionIfEmptyGroundedClaims(llmResponse.answer(), validation, sufficiency);

        UUID assistantMessageId = UUID.randomUUID();
        List<Evidence> boundSnapshots = bindEvidenceToMessageSnapshots(selectedEvidence);

        Message assistantMessage = repository.saveMessage(new Message(
            assistantMessageId,
            conversation.id(),
            userMessage.id(),
            MessageRole.ASSISTANT,
            finalAnswerText,
            finalLanguage,
            validation.answerStatus(),
            provider.metadata().providerId(),
            provider.metadata().modelName(),
            promptVersion,
            llmResponse.tokenUsage() != null ? llmResponse.tokenUsage() : Map.of(),
            null,
            combinedLimitations.stream().distinct().toList(),
            llmResponse.followUpSuggestions() != null ? llmResponse.followUpSuggestions() : List.of(),
            translatedAnswer,
            corrId,
            Instant.now()
        ));

        Map<String, UUID> evidenceIdToSnapshotId = new LinkedHashMap<>();
        for (Evidence snap : boundSnapshots) {
            evidenceIdToSnapshotId.put(snap.evidenceId(), snap.snapshotId());
        }
        if (!boundSnapshots.isEmpty()) {
            repository.saveEvidenceSnapshots(assistantMessageId, boundSnapshots);
        }

        List<Citation> boundCitations = bindCitationsToSnapshots(validation.citations(), evidenceIdToSnapshotId);
        if (!boundCitations.isEmpty()) {
            repository.saveCitations(assistantMessageId, boundCitations);
        }
        if (!validation.claims().isEmpty()) {
            repository.saveClaims(assistantMessageId, validation.claims(), evidenceIdToSnapshotId);
        }
        repository.touchConversation(conversation.id());

        int inputTokens = extractTokenCount(llmResponse.tokenUsage(), "inputTokens");
        int outputTokens = extractTokenCount(llmResponse.tokenUsage(), "outputTokens");
        recordGenerationEvent(conversation.id(), assistantMessageId, userId, effectiveOrgId,
            provider.metadata(), promptVersion, retrievalMs, generationMs, validationMs,
            inputTokens, outputTokens, boundSnapshots.size(), validation.answerStatus().name(), null, corrId);

        recordTimers(totalStartNs, retrievalMs, generationMs, validationMs, validation.answerStatus());
        log.info("AI RAG completed [corrId={}, convId={}, status={}, evidence={}, claims={}, citations={}]",
            corrId, conversation.id(), validation.answerStatus(), boundSnapshots.size(), validation.claims().size(), boundCitations.size());

        return new AiAnswer(
            assistantMessageId,
            conversation.id(),
            userMessage.id(),
            MessageRole.ASSISTANT,
            assistantMessage.content(),
            finalLanguage,
            validation.answerStatus(),
            translatedAnswer,
            validation.claims(),
            boundCitations,
            boundSnapshots,
            assistantMessage.limitations(),
            assistantMessage.followUpSuggestions(),
            provider.metadata().providerId(),
            provider.metadata().modelName(),
            promptVersion,
            assistantMessage.tokenUsage(),
            validation.assessment(),
            corrId,
            assistantMessage.createdAt()
        );
    }

    @Transactional
    public AiAnswer regenerateMessage(UUID assistantMessageId, UUID userId, boolean isPlatformAdmin, String correlationId) {
        Message existing = repository.findMessageById(assistantMessageId)
            .orElseThrow(() -> new AiResourceNotFoundException("Message not found: " + assistantMessageId));
        conversationService.getOwnedConversation(existing.conversationId(), userId);
        if (existing.role() != MessageRole.ASSISTANT || existing.parentMessageId() == null) {
            throw new IllegalArgumentException("Only assistant answers linked to a user question can be regenerated");
        }
        Message parentQuestion = repository.findMessageById(existing.parentMessageId())
            .orElseThrow(() -> new AiResourceNotFoundException("Original question message not found"));

        return askQuestion(
            existing.conversationId(),
            userId,
            isPlatformAdmin,
            parentQuestion.content(),
            existing.languageCode(),
            RetrievalFilter.empty(),
            null,
            correlationId
        );
    }

    private Conversation resolveOrCreateConversation(
        UUID conversationId,
        UUID userId,
        boolean platformAdmin,
        String question,
        String responseLanguage,
        RetrievalFilter filter
    ) {
        if (conversationId != null) {
            return conversationService.getOwnedConversation(conversationId, userId);
        }
        String generatedTitle = question.length() > 70 ? question.substring(0, 70).trim() + "..." : question;
        UUID orgId = filter != null ? filter.organizationId() : null;
        return conversationService.createConversation(userId, orgId, generatedTitle, responseLanguage, platformAdmin);
    }

    private String validateQuestion(String rawQuestion) {
        if (rawQuestion == null || rawQuestion.isBlank()) {
            throw new IllegalArgumentException("Question must not be empty");
        }
        String trimmed = rawQuestion.trim();
        if (trimmed.length() > properties.getMaxQuestionLength()) {
            throw new IllegalArgumentException("Question exceeds maximum allowed length of " + properties.getMaxQuestionLength() + " characters");
        }
        return trimmed;
    }

    private String validateResponseLanguage(String lang) {
        if (lang == null || lang.isBlank()) {
            return null;
        }
        String clean = lang.trim().toLowerCase();
        if (!properties.supportedLanguageSet().contains(clean)) {
            throw new IllegalArgumentException("Unsupported responseLanguage: " + lang);
        }
        return clean;
    }

    private String summarizeHistory(List<Message> history) {
        if (history == null || history.isEmpty()) {
            return "";
        }
        return history.stream()
            .filter(m -> m.role() == MessageRole.USER)
            .map(Message::content)
            .reduce((a, b) -> a + " " + b)
            .orElse("");
    }

    private LlmResponse deterministicAbstention(EvidenceSufficiency sufficiency, String lang) {
        boolean restricted = sufficiency.status() == EvidenceSufficiency.Status.RESTRICTED;
        String status = restricted ? AnswerStatus.RESTRICTED.name() : AnswerStatus.INSUFFICIENT_EVIDENCE.name();
        String msg = restricted
            ? "Relevant archive records are restricted under cultural-governance or access controls and cannot be used in this response."
            : "The available authorized EchoArchive sources do not provide sufficient evidence to answer this question.";
        if ("hi".equalsIgnoreCase(lang) && !restricted) {
            msg = "उपलब्ध अधिकृत अभिलेखागार स्रोतों में इस प्रश्न का उत्तर देने के लिए पर्याप्त प्रमाण नहीं हैं।";
        }
        return new LlmResponse(
            "{}",
            msg,
            lang,
            status,
            List.of(),
            List.of(),
            List.of(sufficiency.rationale()),
            List.of("Try broadening language filters or specifying another collection."),
            Map.of("inputTokens", 0, "outputTokens", 0, "abstention", true),
            0L
        );
    }

    private String enforceAbstentionIfEmptyGroundedClaims(String answer, ValidationResult validation, EvidenceSufficiency sufficiency) {
        if (validation.answerStatus() == AnswerStatus.INSUFFICIENT_EVIDENCE
            && sufficiency.status() != EvidenceSufficiency.Status.INSUFFICIENT
            && validation.claims().isEmpty()
            && properties.isRequireGroundedAnswers()) {
            return "The generated claims could not be verified against authorized EchoArchive evidence, so the assistant abstained from presenting unverified facts.";
        }
        return answer;
    }

    private List<Evidence> bindEvidenceToMessageSnapshots(List<Evidence> selectedEvidence) {
        return selectedEvidence.stream()
            .map(ev -> new Evidence(
                ev.evidenceId(), UUID.randomUUID(), ev.knowledgeDocumentId(), ev.recordId(),
                ev.chunkId(), ev.organizationId(), ev.collectionId(), ev.sourceType(), ev.sourceId(),
                ev.sourceVersion(), ev.languageCode(), ev.title(), ev.excerpt(), ev.sourceReference(),
                ev.provenanceStatus(), ev.sourceStatus(), ev.retrievalScore(), ev.retrievalRank(),
                ev.evidenceHash(), ev.translatedSource(), ev.provenanceSummary()
            ))
            .toList();
    }

    private List<Citation> bindCitationsToSnapshots(List<Citation> citations, Map<String, UUID> snapshotMap) {
        return citations.stream()
            .map(c -> new Citation(
                c.id(), c.citationKey(), c.evidenceId(), snapshotMap.get(c.evidenceId()),
                c.recordId(), c.chunkId(), c.sourceType(), c.sourceId(), c.sourceVersion(),
                c.title(), c.languageCode(), c.sourceReference(), c.translatedSource()
            ))
            .toList();
    }

    private void recordGenerationEvent(
        UUID convId, UUID msgId, UUID userId, UUID orgId, LlmProviderMetadata meta,
        String promptVersion, long retrievalMs, long genMs, long valMs,
        int inputTokens, int outputTokens, int evidenceCount, String status, String errCode, String corrId
    ) {
        try {
            repository.recordGenerationEvent(new GenerationEvent(
                UUID.randomUUID(), convId, msgId, userId, orgId,
                meta.providerId(), meta.modelName(), promptVersion,
                retrievalMs, genMs, valMs, inputTokens, outputTokens, evidenceCount,
                status, errCode == null ? null : redactor.redactForLogs(errCode), corrId, Instant.now()
            ));
        } catch (Exception ex) {
            log.warn("Failed recording AI generation telemetry: {}", ex.getMessage());
        }
    }

    private void recordTimers(long totalStartNs, long retrievalMs, long genMs, long valMs, AnswerStatus status) {
        if (meterRegistry == null) return;
        long totalMs = (System.nanoTime() - totalStartNs) / 1_000_000L;
        Timer.builder("echo.ai.request.duration").tag("status", status.name()).register(meterRegistry)
            .record(java.time.Duration.ofMillis(totalMs));
        Timer.builder("echo.ai.retrieval.duration").register(meterRegistry).record(java.time.Duration.ofMillis(retrievalMs));
        Timer.builder("echo.ai.generation.duration").register(meterRegistry).record(java.time.Duration.ofMillis(genMs));
        Timer.builder("echo.ai.validation.duration").register(meterRegistry).record(java.time.Duration.ofMillis(valMs));
    }

    private void incrementCounter(String name, String tagKey, String tagVal) {
        if (meterRegistry == null) return;
        Counter.builder(name).tag(tagKey, tagVal).register(meterRegistry).increment();
    }

    private int extractTokenCount(Map<String, Object> usage, String key) {
        if (usage == null) return 0;
        Object v = usage.get(key);
        return v instanceof Number n ? n.intValue() : 0;
    }
}
