package com.echoarchive.ai.domain.service;

import com.echoarchive.ai.config.AiProperties;
import com.echoarchive.ai.domain.model.Evidence;
import com.echoarchive.ai.domain.port.AiAuthorizationPort;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/**
 * Selects, re-authorizes, deduplicates, and bounds retrieved evidence before context assembly.
 */
@Service
public class EvidenceSelectionService {

    private static final Set<String> EXCLUDED_STATUSES = Set.of(
        "DRAFT", "SUBMITTED", "IN_REVIEW", "REJECTED", "ARCHIVED", "DELETED", "SUPERSEDED", "INVALIDATED"
    );

    private final AiAuthorizationPort authorizationPort;
    private final AiProperties properties;

    public EvidenceSelectionService(AiAuthorizationPort authorizationPort, AiProperties properties) {
        this.authorizationPort = authorizationPort;
        this.properties = properties;
    }

    public List<Evidence> select(List<Evidence> candidates, UUID userId, boolean isPlatformAdmin) {
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }

        List<Evidence> permitted = new ArrayList<>();
        Set<UUID> seenChunkIds = new HashSet<>();

        for (Evidence candidate : candidates) {
            if (candidate == null || candidate.chunkId() == null || candidate.excerpt() == null || candidate.excerpt().isBlank()) {
                continue;
            }
            if (seenChunkIds.contains(candidate.chunkId())) {
                continue;
            }
            if (candidate.sourceStatus() != null && EXCLUDED_STATUSES.contains(candidate.sourceStatus().toUpperCase(Locale.ROOT))) {
                continue;
            }
            if (!authorizationPort.isEvidencePermittedForAi(candidate, userId, isPlatformAdmin)) {
                continue;
            }
            if (isNearDuplicateFromSameRecord(candidate, permitted)) {
                continue;
            }
            seenChunkIds.add(candidate.chunkId());
            permitted.add(candidate);
        }

        // Prefer verified sources first while preserving retrieval relevance ordering
        permitted.sort(Comparator
            .comparing((Evidence e) -> "VERIFIED".equalsIgnoreCase(e.provenanceStatus()) ? 0 : 1)
            .thenComparing(Comparator.comparingDouble(Evidence::retrievalScore).reversed())
        );

        int maxItems = Math.max(1, properties.getMaxEvidenceItems());
        List<Evidence> bounded = new ArrayList<>();
        int rank = 1;
        for (Evidence ev : permitted) {
            if (rank > maxItems) {
                break;
            }
            String truncatedExcerpt = ev.excerpt().length() > 1400
                ? ev.excerpt().substring(0, 1400).trim() + "..."
                : ev.excerpt().trim();
            String hash = ev.evidenceHash() != null && !ev.evidenceHash().isBlank()
                ? ev.evidenceHash()
                : sha256(truncatedExcerpt);

            bounded.add(new Evidence(
                "evidence-" + rank,
                ev.snapshotId(),
                ev.knowledgeDocumentId(),
                ev.recordId(),
                ev.chunkId(),
                ev.organizationId(),
                ev.collectionId(),
                ev.sourceType(),
                ev.sourceId(),
                ev.sourceVersion(),
                ev.languageCode(),
                ev.title(),
                truncatedExcerpt,
                ev.sourceReference(),
                ev.provenanceStatus(),
                ev.sourceStatus(),
                ev.retrievalScore(),
                rank,
                hash,
                ev.translatedSource(),
                ev.provenanceSummary()
            ));
            rank++;
        }
        return bounded;
    }

    private boolean isNearDuplicateFromSameRecord(Evidence candidate, List<Evidence> alreadySelected) {
        if (candidate.recordId() == null) {
            return false;
        }
        String normNew = normalizeForDedup(candidate.excerpt());
        for (Evidence existing : alreadySelected) {
            if (!candidate.recordId().equals(existing.recordId())) {
                continue;
            }
            // Keep differing source versions or source types if they preserve distinct perspectives
            if (candidate.sourceVersion() != existing.sourceVersion() || candidate.sourceType() != existing.sourceType()) {
                continue;
            }
            String normExisting = normalizeForDedup(existing.excerpt());
            if (normExisting.equals(normNew) || (normNew.length() > 40 && normExisting.contains(normNew.substring(0, Math.min(60, normNew.length()))))) {
                return true;
            }
        }
        return false;
    }

    private String normalizeForDedup(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    private String sha256(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return Integer.toHexString(text.hashCode());
        }
    }
}
