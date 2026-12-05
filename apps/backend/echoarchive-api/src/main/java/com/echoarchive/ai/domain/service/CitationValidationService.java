package com.echoarchive.ai.domain.service;

import com.echoarchive.ai.config.AiProperties;
import com.echoarchive.ai.domain.model.*;
import com.echoarchive.ai.domain.port.AiAuthorizationPort;
import com.echoarchive.ai.domain.port.LlmResponse;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Deterministically validates every model-generated citation and factual claim
 * against supplied Evidence items and live user authorization.
 */
@Service
public class CitationValidationService {

    private final AiAuthorizationPort authorizationPort;
    private final AiProperties properties;

    public CitationValidationService(AiAuthorizationPort authorizationPort, AiProperties properties) {
        this.authorizationPort = authorizationPort;
        this.properties = properties;
    }

    public ValidationResult validate(
        LlmResponse llmResponse,
        List<Evidence> suppliedEvidence,
        EvidenceSufficiency sufficiency,
        UUID userId,
        boolean isPlatformAdmin
    ) {
        Map<String, Evidence> evidenceById = new LinkedHashMap<>();
        for (Evidence ev : suppliedEvidence) {
            evidenceById.put(ev.evidenceId(), ev);
        }

        List<String> warnings = new ArrayList<>();
        int rejectedCitations = 0;

        List<Citation> validatedCitations = new ArrayList<>();
        Map<String, Citation> citationByEvidenceId = new LinkedHashMap<>();
        Set<String> validEvidenceIds = new LinkedHashSet<>();

        if (llmResponse.citations() != null) {
            for (LlmResponse.GeneratedCitation gc : llmResponse.citations()) {
                Evidence ev = evidenceById.get(gc.evidenceId());
                if (ev == null) {
                    rejectedCitations++;
                    warnings.add("Rejected unknown model citation referencing non-existent evidenceId: " + gc.evidenceId());
                    continue;
                }
                if (!matchesOptionalUuid(gc.recordId(), ev.recordId()) || !matchesOptionalUuid(gc.chunkId(), ev.chunkId())) {
                    rejectedCitations++;
                    warnings.add("Rejected citation with mismatched recordId/chunkId for " + gc.evidenceId());
                    continue;
                }
                if (!authorizationPort.isEvidencePermittedForAi(ev, userId, isPlatformAdmin)) {
                    rejectedCitations++;
                    warnings.add("Rejected citation blocked by live permission check for " + gc.evidenceId());
                    continue;
                }

                String citationKey = (gc.citationId() == null || gc.citationId().isBlank())
                    ? "citation-" + (validatedCitations.size() + 1)
                    : gc.citationId();

                // Always resolve SourceReference from trusted backend Evidence metadata
                Citation cit = new Citation(
                    UUID.randomUUID(),
                    citationKey,
                    ev.evidenceId(),
                    ev.snapshotId(),
                    ev.recordId(),
                    ev.chunkId(),
                    ev.sourceType(),
                    ev.sourceId(),
                    ev.sourceVersion(),
                    ev.title(),
                    ev.languageCode(),
                    ev.sourceReference(),
                    ev.translatedSource()
                );
                validatedCitations.add(cit);
                citationByEvidenceId.putIfAbsent(ev.evidenceId(), cit);
                validEvidenceIds.add(ev.evidenceId());
            }
        }

        List<Claim> validatedClaims = new ArrayList<>();
        int unsupportedClaims = 0;
        int supportedClaims = 0;

        if (llmResponse.claims() != null) {
            int idx = 1;
            for (LlmResponse.GeneratedClaim rawClaim : llmResponse.claims()) {
                if (rawClaim.text() == null || rawClaim.text().isBlank()) {
                    continue;
                }
                List<String> matchedEvIds = rawClaim.evidenceIds() == null ? List.of() :
                    rawClaim.evidenceIds().stream()
                        .filter(evidenceById::containsKey)
                        .filter(id -> authorizationPort.isEvidencePermittedForAi(evidenceById.get(id), userId, isPlatformAdmin))
                        .distinct()
                        .toList();

                // Auto-create canonical citation if claim points to valid supplied evidence without an explicit citation item
                List<String> linkedCitIds = new ArrayList<>();
                for (String evId : matchedEvIds) {
                    Citation cit = citationByEvidenceId.get(evId);
                    if (cit == null && !properties.isCitationValidationEnabled()) {
                        Evidence ev = evidenceById.get(evId);
                        cit = new Citation(
                            UUID.randomUUID(), "citation-" + (validatedCitations.size() + 1),
                            ev.evidenceId(), ev.snapshotId(), ev.recordId(), ev.chunkId(),
                            ev.sourceType(), ev.sourceId(), ev.sourceVersion(),
                            ev.title(), ev.languageCode(), ev.sourceReference(), ev.translatedSource()
                        );
                        validatedCitations.add(cit);
                        citationByEvidenceId.put(evId, cit);
                    }
                    if (cit != null) {
                        linkedCitIds.add(cit.citationKey());
                        validEvidenceIds.add(evId);
                    }
                }

                Claim.GroundingStatus groundingStatus;
                if (matchedEvIds.isEmpty()) {
                    unsupportedClaims++;
                    groundingStatus = Claim.GroundingStatus.UNSUPPORTED;
                    warnings.add("Claim lacked valid supporting evidenceId and was marked UNSUPPORTED.");
                    if (properties.isRequireGroundedAnswers()) {
                        // Drop hallucinated ungrounded claims in strict grounded mode
                        continue;
                    }
                } else if (sufficiency != null && sufficiency.status() == EvidenceSufficiency.Status.CONFLICTING
                    || "PARTIAL".equalsIgnoreCase(rawClaim.confidence())) {
                    groundingStatus = Claim.GroundingStatus.PARTIAL;
                    supportedClaims++;
                } else {
                    groundingStatus = Claim.GroundingStatus.SUPPORTED;
                    supportedClaims++;
                }

                String claimKey = (rawClaim.claimId() == null || rawClaim.claimId().isBlank())
                    ? "claim-" + idx
                    : rawClaim.claimId();
                idx++;

                Map<String, String> rels = new LinkedHashMap<>();
                for (String evId : matchedEvIds) {
                    String r = rawClaim.evidenceRelationships() != null ? rawClaim.evidenceRelationships().get(evId) : null;
                    if (r == null) {
                        r = (sufficiency != null && sufficiency.status() == EvidenceSufficiency.Status.CONFLICTING && idx > 2)
                            ? "CONTRADICTS"
                            : "SUPPORTS";
                    }
                    rels.put(evId, r);
                }

                validatedClaims.add(new Claim(
                    UUID.randomUUID(),
                    claimKey,
                    rawClaim.text(),
                    groundingStatus,
                    matchedEvIds,
                    linkedCitIds,
                    groundingStatus == Claim.GroundingStatus.SUPPORTED ? 1.0 : 0.65,
                    rels
                ));
            }
        }

        AnswerStatus finalStatus = resolveFinalAnswerStatus(llmResponse, sufficiency, validatedClaims, unsupportedClaims);
        int rawCitCount = llmResponse.citations() == null ? 0 : llmResponse.citations().size();
        int rawClaimCount = llmResponse.claims() == null ? 0 : llmResponse.claims().size();

        double citationPrecision = rawCitCount == 0
            ? (validatedCitations.isEmpty() ? 1.0 : 1.0)
            : (double) validatedCitations.size() / rawCitCount;
        double citationCoverage = validatedClaims.isEmpty()
            ? (finalStatus == AnswerStatus.INSUFFICIENT_EVIDENCE || finalStatus == AnswerStatus.RESTRICTED ? 1.0 : 0.0)
            : (double) validatedClaims.stream().filter(c -> !c.citationIds().isEmpty()).count() / validatedClaims.size();
        double groundedness = rawClaimCount == 0
            ? (finalStatus == AnswerStatus.INSUFFICIENT_EVIDENCE || finalStatus == AnswerStatus.RESTRICTED ? 1.0 : 0.5)
            : (double) supportedClaims / rawClaimCount;

        AnswerAssessment assessment = new AnswerAssessment(
            finalStatus,
            groundedness,
            citationPrecision,
            citationCoverage,
            finalStatus == AnswerStatus.CONFLICTING_SOURCES || (sufficiency != null && sufficiency.status() == EvidenceSufficiency.Status.CONFLICTING),
            rejectedCitations,
            unsupportedClaims,
            warnings
        );

        return new ValidationResult(validatedClaims, validatedCitations, finalStatus, assessment, warnings);
    }

    private AnswerStatus resolveFinalAnswerStatus(
        LlmResponse llmResponse,
        EvidenceSufficiency sufficiency,
        List<Claim> validatedClaims,
        int unsupportedClaims
    ) {
        if (sufficiency != null) {
            if (sufficiency.status() == EvidenceSufficiency.Status.RESTRICTED) {
                return AnswerStatus.RESTRICTED;
            }
            if (sufficiency.status() == EvidenceSufficiency.Status.INSUFFICIENT) {
                return AnswerStatus.INSUFFICIENT_EVIDENCE;
            }
            if (sufficiency.status() == EvidenceSufficiency.Status.CONFLICTING) {
                return AnswerStatus.CONFLICTING_SOURCES;
            }
        }
        if (validatedClaims.isEmpty() && unsupportedClaims > 0 && properties.isRequireGroundedAnswers()) {
            return AnswerStatus.INSUFFICIENT_EVIDENCE;
        }
        try {
            if (llmResponse.answerStatus() != null) {
                return AnswerStatus.valueOf(llmResponse.answerStatus().toUpperCase(Locale.ROOT));
            }
        } catch (IllegalArgumentException ignored) {
        }
        return sufficiency != null && sufficiency.status() == EvidenceSufficiency.Status.PARTIAL
            ? AnswerStatus.PARTIAL
            : AnswerStatus.SUPPORTED;
    }

    private boolean matchesOptionalUuid(String provided, UUID expected) {
        if (provided == null || provided.isBlank()) {
            return true;
        }
        if (expected == null) {
            return false;
        }
        try {
            return expected.equals(UUID.fromString(provided.trim()));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public record ValidationResult(
        List<Claim> claims,
        List<Citation> citations,
        AnswerStatus answerStatus,
        AnswerAssessment assessment,
        List<String> warnings
    ) {}
}
