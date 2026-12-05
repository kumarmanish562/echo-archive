package com.echoarchive.ai.domain.service;

import com.echoarchive.ai.domain.model.Evidence;
import com.echoarchive.ai.domain.model.EvidenceSufficiency;
import com.echoarchive.ai.domain.model.EvidenceSufficiency.Status;
import com.echoarchive.ai.domain.port.QuestionUnderstanding;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Evaluates whether selected authorized evidence can answer the user's question,
 * detecting abstention conditions, access restrictions, and conflicting sources.
 */
@Service
public class EvidenceSufficiencyService {

    private static final double MIN_RELEVANCE_FLOOR = 0.005;

    public EvidenceSufficiency assess(
        QuestionUnderstanding understanding,
        List<Evidence> selectedEvidence,
        boolean restrictedSourcesFiltered
    ) {
        if (selectedEvidence == null || selectedEvidence.isEmpty()) {
            if (restrictedSourcesFiltered) {
                return new EvidenceSufficiency(
                    Status.RESTRICTED,
                    "Matching materials exist under restricted access or cultural-governance controls and cannot be disclosed.",
                    List.of(),
                    0,
                    0
                );
            }
            return new EvidenceSufficiency(
                Status.INSUFFICIENT,
                "No authorized archive passages matched the query.",
                List.of(),
                0,
                0
            );
        }

        int distinctRecords = (int) selectedEvidence.stream()
            .map(e -> e.recordId() != null ? e.recordId() : e.sourceId())
            .filter(Objects::nonNull)
            .distinct()
            .count();

        double topScore = selectedEvidence.stream()
            .mapToDouble(Evidence::retrievalScore)
            .max()
            .orElse(0.0);

        List<String> conflicts = detectConflicts(selectedEvidence);
        if (!conflicts.isEmpty()) {
            return new EvidenceSufficiency(
                Status.CONFLICTING,
                "Retrieved authorized sources contain differing or disputed accounts that must both be reported.",
                conflicts,
                selectedEvidence.size(),
                distinctRecords
            );
        }

        if (understanding != null
            && understanding.intent() == QuestionUnderstanding.Intent.COMPARISON
            && distinctRecords < 2) {
            return new EvidenceSufficiency(
                Status.PARTIAL,
                "Only one authorized source record matched this comparison question; comparative conclusions are limited.",
                List.of(),
                selectedEvidence.size(),
                distinctRecords
            );
        }

        if (topScore < MIN_RELEVANCE_FLOOR) {
            return new EvidenceSufficiency(
                Status.PARTIAL,
                "Retrieved sources show weak lexical or semantic overlap with the question.",
                List.of(),
                selectedEvidence.size(),
                distinctRecords
            );
        }

        return new EvidenceSufficiency(
            Status.SUFFICIENT,
            "Authorized evidence adequately supports an archive-grounded answer.",
            List.of(),
            selectedEvidence.size(),
            distinctRecords
        );
    }

    private List<String> detectConflicts(List<Evidence> items) {
        if (items.size() < 2) {
            return List.of();
        }
        List<String> notes = new ArrayList<>();
        boolean hasDisputed = items.stream().anyMatch(e -> "DISPUTED".equalsIgnoreCase(e.provenanceStatus()));
        if (hasDisputed) {
            notes.add("One or more cited items carry DISPUTED verification status.");
        }

        // Check contrasting seasonal/historical/factual assertions across distinct sources
        for (int i = 0; i < items.size(); i++) {
            for (int j = i + 1; j < items.size(); j++) {
                Evidence a = items.get(i);
                Evidence b = items.get(j);
                if (Objects.equals(a.recordId(), b.recordId()) && a.sourceVersion() == b.sourceVersion()) {
                    continue;
                }
                String textA = a.excerpt().toLowerCase(Locale.ROOT);
                String textB = b.excerpt().toLowerCase(Locale.ROOT);
                boolean explicitDisagreement =
                    textB.contains("unlike ") || textB.contains("contrary to") || textB.contains("dispute")
                        || hasOpposingNegation(textA, textB);
                if (explicitDisagreement) {
                    notes.add(String.format(
                        Locale.ROOT,
                        "Sources %s (%s) and %s (%s) present differing details.",
                        a.evidenceId(), safeTitle(a), b.evidenceId(), safeTitle(b)
                    ));
                }
            }
        }
        return notes.stream().distinct().toList();
    }

    private boolean hasOpposingNegation(String a, String b) {
        // Detects opposing season/century/exclusivity markers like "only in autumn" vs "spring" or "never" vs "traditionally"
        boolean aNegative = a.contains("not practiced") || a.contains("does not") || a.contains("never used") || a.contains("never celebrated");
        boolean bNegative = b.contains("not practiced") || b.contains("does not") || b.contains("never used") || b.contains("never celebrated");
        return aNegative != bNegative;
    }

    private String safeTitle(Evidence e) {
        return e.title() != null ? e.title() : e.sourceType().name();
    }
}
