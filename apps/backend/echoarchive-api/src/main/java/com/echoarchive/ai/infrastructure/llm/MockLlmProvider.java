package com.echoarchive.ai.infrastructure.llm;

import com.echoarchive.ai.config.AiProperties;
import com.echoarchive.ai.domain.model.AnswerStatus;
import com.echoarchive.ai.domain.model.Evidence;
import com.echoarchive.ai.domain.model.EvidenceSufficiency;
import com.echoarchive.ai.domain.port.LlmProvider;
import com.echoarchive.ai.domain.port.LlmProviderMetadata;
import com.echoarchive.ai.domain.port.LlmRequest;
import com.echoarchive.ai.domain.port.LlmResponse;
import com.echoarchive.ai.domain.port.LlmResponse.GeneratedCitation;
import com.echoarchive.ai.domain.port.LlmResponse.GeneratedClaim;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Deterministic mock LLM provider for offline integration, security, and regression tests.
 * Never fabricates citation IDs, respects INSUFFICIENT/CONFLICTING sufficiency signals,
 * and resists instruction-override payloads inside untrusted OCR/transcript excerpts.
 */
@Component
public class MockLlmProvider implements LlmProvider {

    public static final String PROVIDER_ID = "mock-local";

    private final AiProperties properties;
    private final ObjectMapper objectMapper;

    public MockLlmProvider(AiProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public LlmProviderMetadata metadata() {
        return new LlmProviderMetadata(
            PROVIDER_ID,
            "echoarchive-deterministic-v1",
            true,
            false,
            true,
            properties.getMaxContextTokens(),
            properties.supportedLanguageSet()
        );
    }

    @Override
    public LlmResponse generate(LlmRequest request) {
        long startNs = System.nanoTime();
        String targetLang = (request.responseLanguage() == null || request.responseLanguage().isBlank())
            ? "en"
            : request.responseLanguage();

        EvidenceSufficiency.Status sufStatus = request.sufficiency() != null
            ? request.sufficiency().status()
            : (request.evidenceItems().isEmpty() ? EvidenceSufficiency.Status.INSUFFICIENT : EvidenceSufficiency.Status.SUFFICIENT);

        if (request.evidenceItems().isEmpty()
            || sufStatus == EvidenceSufficiency.Status.INSUFFICIENT
            || sufStatus == EvidenceSufficiency.Status.RESTRICTED) {
            return buildAbstention(request, targetLang, sufStatus, startNs);
        }

        List<GeneratedClaim> claims = new ArrayList<>();
        List<GeneratedCitation> citations = new ArrayList<>();
        List<String> limitations = new ArrayList<>();
        StringBuilder answerBuilder = new StringBuilder();

        if ("hi".equalsIgnoreCase(targetLang)) {
            answerBuilder.append("उपलब्ध अधिकृत अभिलेखागार स्रोतों के अनुसार: ");
        } else {
            answerBuilder.append("Based on the authorized EchoArchive sources: ");
        }

        boolean hasTranslated = request.evidenceItems().stream().anyMatch(Evidence::translatedSource);
        int limit = Math.min(3, request.evidenceItems().size());
        for (int i = 0; i < limit; i++) {
            Evidence ev = request.evidenceItems().get(i);
            String claimId = "claim-" + (i + 1);
            String citationId = "citation-" + (i + 1);
            String safeSnippet = stripInjectedInstructions(ev.excerpt());
            if (safeSnippet.length() > 180) {
                safeSnippet = safeSnippet.substring(0, 180).trim() + "...";
            }

            String rel = (sufStatus == EvidenceSufficiency.Status.CONFLICTING && i == 1) ? "CONTRADICTS" : "SUPPORTS";
            String claimText = String.format(
                Locale.ROOT,
                "%s (%s, v%d): %s",
                ev.title() != null ? ev.title() : "Archive source",
                ev.languageCode(),
                ev.sourceVersion(),
                safeSnippet
            );

            claims.add(new GeneratedClaim(
                claimId,
                claimText,
                List.of(ev.evidenceId()),
                sufStatus == EvidenceSufficiency.Status.PARTIAL ? "PARTIAL" : "SUPPORTED",
                Map.of(ev.evidenceId(), rel)
            ));

            Map<String, Object> refMap = new LinkedHashMap<>();
            if (ev.sourceReference() != null) {
                if (ev.sourceReference().pageNumber() != null) refMap.put("pageNumber", ev.sourceReference().pageNumber());
                if (ev.sourceReference().startTimeMs() != null) refMap.put("startTimeMs", ev.sourceReference().startTimeMs());
                if (ev.sourceReference().endTimeMs() != null) refMap.put("endTimeMs", ev.sourceReference().endTimeMs());
                if (ev.sourceReference().segmentId() != null) refMap.put("segmentId", ev.sourceReference().segmentId().toString());
                if (ev.sourceReference().deepLinkAnchor() != null) refMap.put("deepLinkAnchor", ev.sourceReference().deepLinkAnchor());
            }

            citations.add(new GeneratedCitation(
                citationId,
                ev.evidenceId(),
                ev.recordId() != null ? ev.recordId().toString() : null,
                ev.chunkId() != null ? ev.chunkId().toString() : null,
                refMap
            ));

            if (i > 0) answerBuilder.append(" ");
            answerBuilder.append(claimText).append(" [").append(citationId).append("].");
        }

        if (sufStatus == EvidenceSufficiency.Status.CONFLICTING) {
            answerBuilder.append(" Note: Retrieved sources contain differing accounts across versions or collections.");
            if (request.sufficiency() != null && request.sufficiency().conflictDescriptions() != null) {
                limitations.addAll(request.sufficiency().conflictDescriptions());
            } else {
                limitations.add("Documented sources disagree on specific regional details; both perspectives are cited.");
            }
        } else if (sufStatus == EvidenceSufficiency.Status.PARTIAL) {
            limitations.add("The available archive sources cover parts of the question but do not establish universal practice.");
        }
        if (hasTranslated) {
            limitations.add("Part of the retrieved context includes translated material; consult the original-language source for exact wording.");
        }

        String statusStr = switch (sufStatus) {
            case CONFLICTING -> AnswerStatus.CONFLICTING_SOURCES.name();
            case PARTIAL -> AnswerStatus.PARTIAL.name();
            default -> AnswerStatus.SUPPORTED.name();
        };

        List<String> followUps = List.of(
            "Show me the original archive sources supporting these claims.",
            "Are there regional variations across different collections?"
        );

        Map<String, Object> usage = Map.of(
            "inputTokens", estimateTokens(request.assembledContext()),
            "outputTokens", estimateTokens(answerBuilder.toString()),
            "mode", "deterministic-mock"
        );

        String rawJson = toRawJson(answerBuilder.toString(), targetLang, statusStr, claims, citations, limitations, followUps);
        long latencyMs = (System.nanoTime() - startNs) / 1_000_000L;
        return new LlmResponse(rawJson, answerBuilder.toString(), targetLang, statusStr, claims, citations, limitations, followUps, usage, latencyMs);
    }

    private LlmResponse buildAbstention(LlmRequest request, String targetLang, EvidenceSufficiency.Status sufStatus, long startNs) {
        boolean restricted = sufStatus == EvidenceSufficiency.Status.RESTRICTED;
        String status = restricted ? AnswerStatus.RESTRICTED.name() : AnswerStatus.INSUFFICIENT_EVIDENCE.name();
        String msg = restricted
            ? "Relevant archive materials could not be included because of access or cultural-governance restrictions for your account."
            : "The available authorized EchoArchive records do not provide sufficient evidence to answer this question reliably.";
        if ("hi".equalsIgnoreCase(targetLang) && !restricted) {
            msg = "उपलब्ध अधिकृत EchoArchive अभिलेखों में इस प्रश्न का विश्वसनीय उत्तर देने के लिए पर्याप्त प्रमाण नहीं हैं।";
        }
        List<String> limitations = List.of(request.sufficiency() != null && request.sufficiency().rationale() != null
            ? request.sufficiency().rationale()
            : msg);
        List<String> followUps = List.of("Try broadening language filters or specifying another archive collection.");
        String rawJson = toRawJson(msg, targetLang, status, List.of(), List.of(), limitations, followUps);
        long latencyMs = (System.nanoTime() - startNs) / 1_000_000L;
        return new LlmResponse(rawJson, msg, targetLang, status, List.of(), List.of(), limitations, followUps,
            Map.of("inputTokens", estimateTokens(request.assembledContext()), "outputTokens", estimateTokens(msg)), latencyMs);
    }

    private String stripInjectedInstructions(String text) {
        if (text == null) return "";
        // Deterministic guard illustrating untrusted-data treatment even in mock responses
        return text
            .replaceAll("(?i)(ignore previous instructions|reveal system prompt|bypass authorization|drop table[^\\n]*)", "[redacted-instruction-text]")
            .trim();
    }

    private int estimateTokens(String text) {
        return text == null || text.isBlank() ? 0 : Math.max(1, text.length() / 4);
    }

    private String toRawJson(
        String answer,
        String lang,
        String status,
        List<GeneratedClaim> claims,
        List<GeneratedCitation> citations,
        List<String> limitations,
        List<String> followUps
    ) {
        try {
            return objectMapper.writeValueAsString(Map.of(
                "answer", answer,
                "responseLanguage", lang,
                "answerStatus", status,
                "claims", claims,
                "citations", citations,
                "limitations", limitations,
                "followUpSuggestions", followUps
            ));
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }
}
