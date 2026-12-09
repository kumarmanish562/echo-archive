package com.echoarchive.discoveryintelligence.application.recommendation;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceRepository;
import com.echoarchive.discoveryintelligence.domain.port.RecommendationCandidateProvider;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Generates candidate recommendations from APPROVED or ACTIVE evidence-backed cultural relationships.
 * Proposed, rejected, or deprecated relationships are strictly excluded.
 */
@Component
public class RelationshipCandidateProvider implements RecommendationCandidateProvider {

    private final DiscoveryIntelligenceRepository repository;

    public RelationshipCandidateProvider(DiscoveryIntelligenceRepository repository) {
        this.repository = repository;
    }

    @Override
    public String providerName() {
        return "cultural-relationship-provider";
    }

    @Override
    public List<RecommendationCandidate> generateCandidates(RecommendationRequest request, DiscoveryProfile profile) {
        if (request.contextRecordId() == null) {
            return List.of();
        }
        List<KnowledgeRelationship> relationships = repository.findRelationshipsForRecord(request.contextRecordId(), true);
        if (relationships.isEmpty()) {
            return List.of();
        }

        List<UUID> relatedIds = new ArrayList<>();
        Map<UUID, KnowledgeRelationship> relByTarget = new LinkedHashMap<>();
        for (KnowledgeRelationship rel : relationships) {
            if (!rel.status().isDiscoverableForDiscovery()) {
                continue;
            }
            UUID otherId = request.contextRecordId().equals(rel.sourceRecordId())
                ? rel.targetRecordId()
                : rel.sourceRecordId();
            if (otherId != null && !otherId.equals(request.contextRecordId())) {
                relatedIds.add(otherId);
                relByTarget.putIfAbsent(otherId, rel);
            }
        }
        if (relatedIds.isEmpty()) {
            return List.of();
        }

        Map<UUID, ArchiveCandidateMetadata> records = repository.findArchiveRecordMetadataByIds(relatedIds);
        List<RecommendationCandidate> candidates = new ArrayList<>();
        for (UUID targetId : relatedIds) {
            ArchiveCandidateMetadata meta = records.get(targetId);
            KnowledgeRelationship rel = relByTarget.get(targetId);
            if (meta == null || rel == null) {
                continue;
            }
            List<EvidenceRef> evidenceRefs = rel.evidence().stream()
                .map(ev -> new EvidenceRef(
                    ev.sourceRecordId() != null ? ev.sourceRecordId() : rel.sourceRecordId(),
                    "CULTURAL_RELATIONSHIP_EVIDENCE",
                    Optional.ofNullable(ev.sourceReference()).map(Object::toString).orElse(rel.id().toString()),
                    ev.knowledgeDocumentId(),
                    ev.knowledgeChunkId(),
                    ev.excerpt()
                ))
                .toList();

            double score = Math.min(1.0, rel.confidence() != null ? rel.confidence() : 0.85);
            String desc = "Documented cultural relationship (" + rel.relationshipType().name() + ")"
                + (rel.description() != null && !rel.description().isBlank() ? ": " + rel.description() : ".");
            CandidateSignal signal = new CandidateSignal("APPROVED_RELATIONSHIP", score, desc, evidenceRefs);

            candidates.add(new RecommendationCandidate(
                meta, 0.0, score, 0.0, 0.0, 0.0, 0.0,
                "CULTURAL_RELATIONSHIP", null, null, List.of(signal), evidenceRefs
            ));
        }
        return candidates;
    }
}
