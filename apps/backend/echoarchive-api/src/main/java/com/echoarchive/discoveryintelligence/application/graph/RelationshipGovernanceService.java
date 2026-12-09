package com.echoarchive.discoveryintelligence.application.graph;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.*;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceAuthorizationPort;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Governance service for proposing, validating evidence, and reviewing cultural relationships.
 * AI-generated relationship proposals always start in PROPOSED status and cannot bypass human review.
 */
@Service("discoveryIntelligenceRelationshipService")
public class RelationshipGovernanceService {

    private final DiscoveryIntelligenceRepository repository;
    private final DiscoveryIntelligenceAuthorizationPort authorizationPort;

    public RelationshipGovernanceService(
        DiscoveryIntelligenceRepository repository,
        DiscoveryIntelligenceAuthorizationPort authorizationPort
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
    }

    @Transactional
    public KnowledgeRelationship proposeRelationship(
        UUID userId,
        boolean platformAdmin,
        UUID sourceRecordId,
        UUID targetRecordId,
        KnowledgeRelationshipType relationshipType,
        String description,
        ProposalOrigin origin,
        Double confidence,
        String evidenceAssessment,
        List<Map<String, Object>> evidenceItems
    ) {
        authorizationPort.assertRecordPermission(userId, sourceRecordId, "discovery_intelligence.relationship.propose", platformAdmin);
        if (!authorizationPort.isRecordViewable(userId, targetRecordId, platformAdmin)) {
            throw new AccessDeniedException("Not authorized to reference target archive record: " + targetRecordId);
        }
        if (sourceRecordId.equals(targetRecordId)) {
            throw new IllegalArgumentException("Source and target records must be distinct");
        }
        if (relationshipType == null) {
            throw new IllegalArgumentException("relationshipType is required");
        }
        if (evidenceItems == null || evidenceItems.isEmpty()) {
            throw new IllegalArgumentException("At least one supporting evidence reference is required");
        }
        if (relationshipType.requiresStrongEvidence() && (evidenceAssessment == null || evidenceAssessment.isBlank())) {
            throw new IllegalArgumentException(
                "Relationship type " + relationshipType + " requires explicit evidenceAssessment explaining documentary support"
            );
        }

        ArchiveCandidateMetadata sourceMeta = repository.findArchiveRecordMetadata(sourceRecordId)
            .orElseThrow(() -> new IllegalArgumentException("Source archive record not found: " + sourceRecordId));

        UUID relId = UUID.randomUUID();
        Instant now = Instant.now();

        List<RelationshipEvidence> evidenceList = evidenceItems.stream()
            .map(item -> {
                UUID evRecordId = parseUuid(item.get("sourceRecordId"), sourceRecordId);
                if (!authorizationPort.isRecordViewable(userId, evRecordId, platformAdmin)) {
                    throw new AccessDeniedException("Not authorized to cite evidence archive record: " + evRecordId);
                }
                return new RelationshipEvidence(
                    UUID.randomUUID(),
                    relId,
                    evRecordId,
                    parseUuid(item.get("knowledgeDocumentId"), null),
                    parseUuid(item.get("knowledgeChunkId"), null),
                    item,
                    item.get("excerpt") != null ? String.valueOf(item.get("excerpt")) : null,
                    userId,
                    now
                );
            })
            .toList();

        KnowledgeRelationship rel = new KnowledgeRelationship(
            relId,
            sourceRecordId,
            targetRecordId,
            null,
            null,
            EntityType.ARCHIVE_RECORD,
            EntityType.ARCHIVE_RECORD,
            relationshipType,
            description,
            RelationshipStatus.PROPOSED,
            origin != null ? origin : ProposalOrigin.HUMAN,
            confidence,
            evidenceAssessment,
            sourceMeta.organizationId(),
            userId,
            null,
            null,
            null,
            evidenceList,
            now,
            now
        );
        return repository.saveRelationship(rel);
    }

    @Transactional
    public KnowledgeRelationship reviewRelationship(
        UUID reviewerId,
        boolean platformAdmin,
        UUID relationshipId,
        RelationshipReviewDecision decision,
        String reviewNotes
    ) {
        authorizationPort.assertUserActive(reviewerId);
        KnowledgeRelationship existing = repository.findRelationshipById(relationshipId)
            .orElseThrow(() -> new IllegalArgumentException("Relationship not found: " + relationshipId));

        authorizationPort.assertPermission(
            reviewerId,
            existing.organizationId(),
            "discovery_intelligence.relationship.review",
            platformAdmin
        );

        if ((decision == RelationshipReviewDecision.APPROVE || decision == RelationshipReviewDecision.ACTIVATE)
            && !platformAdmin
            && reviewerId.equals(existing.createdBy())) {
            throw new AccessDeniedException("Proposer cannot self-approve their own cultural relationship proposal");
        }

        RelationshipStatus nextStatus = switch (decision) {
            case START_REVIEW -> RelationshipStatus.UNDER_REVIEW;
            case APPROVE -> RelationshipStatus.APPROVED;
            case ACTIVATE -> RelationshipStatus.ACTIVE;
            case REQUEST_EVIDENCE -> RelationshipStatus.NEEDS_EVIDENCE;
            case REJECT -> RelationshipStatus.REJECTED;
            case MARK_CONTESTED -> RelationshipStatus.CONTESTED;
            case DEPRECATE -> RelationshipStatus.DEPRECATED;
        };

        if ((nextStatus == RelationshipStatus.APPROVED || nextStatus == RelationshipStatus.ACTIVE)
            && (existing.evidence() == null || existing.evidence().isEmpty())) {
            throw new IllegalArgumentException("Cannot approve relationship without supporting evidence");
        }

        return repository.updateRelationshipStatus(
            relationshipId,
            existing.status(),
            nextStatus,
            reviewerId,
            reviewNotes
        );
    }

    public List<KnowledgeRelationship> listByStatus(UUID userId, boolean platformAdmin, RelationshipStatus status, int limit) {
        authorizationPort.assertPermission(userId, null, "discovery_intelligence.relationship.review", platformAdmin);
        return repository.findRelationshipsByStatus(status, Math.min(100, Math.max(1, limit))).stream()
            .filter(r -> r.sourceRecordId() == null || authorizationPort.isRecordViewable(userId, r.sourceRecordId(), platformAdmin))
            .filter(r -> r.targetRecordId() == null || authorizationPort.isRecordViewable(userId, r.targetRecordId(), platformAdmin))
            .toList();
    }

    public List<RelationshipReviewEntry> getReviewHistory(UUID userId, boolean platformAdmin, UUID relationshipId) {
        authorizationPort.assertUserActive(userId);
        KnowledgeRelationship existing = repository.findRelationshipById(relationshipId)
            .orElseThrow(() -> new IllegalArgumentException("Relationship not found: " + relationshipId));
        if ((existing.sourceRecordId() != null && !authorizationPort.isRecordViewable(userId, existing.sourceRecordId(), platformAdmin))
            || (existing.targetRecordId() != null && !authorizationPort.isRecordViewable(userId, existing.targetRecordId(), platformAdmin))) {
            throw new AccessDeniedException("Not authorized to view relationship history");
        }
        return repository.findRelationshipReviewHistory(relationshipId);
    }

    private UUID parseUuid(Object val, UUID fallback) {
        if (val == null) {
            return fallback;
        }
        try {
            return UUID.fromString(String.valueOf(val));
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }
}
