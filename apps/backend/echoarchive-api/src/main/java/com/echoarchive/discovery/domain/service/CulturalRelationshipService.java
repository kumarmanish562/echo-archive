package com.echoarchive.discovery.domain.service;

import com.echoarchive.discovery.domain.model.DiscoveryEnums.*;
import com.echoarchive.discovery.domain.model.GeographicModels.ViewerContext;
import com.echoarchive.discovery.domain.model.TimelineAndRelationshipModels.CulturalRelationship;
import com.echoarchive.discovery.domain.model.TimelineAndRelationshipModels.CulturalRelationshipEvidence;
import com.echoarchive.discovery.domain.port.DiscoveryAuthorizationPort;
import com.echoarchive.discovery.domain.port.DiscoveryRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Evidence-backed cultural relationship discovery and review workflow.
 * Enforces that strong historical claims (such as ORIGINATED_IN) require explicit supporting evidence
 * and human verification rather than automatic inference or self-approval.
 */
@Service
public class CulturalRelationshipService {

    private final DiscoveryRepository repository;
    private final DiscoveryAuthorizationPort authorizationPort;

    public CulturalRelationshipService(
        DiscoveryRepository repository,
        DiscoveryAuthorizationPort authorizationPort
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
    }

    public List<CulturalRelationship> getRecordRelationships(UUID userId, boolean platformAdmin, UUID recordId) {
        authorizationPort.assertUserActive(userId);
        if (!authorizationPort.canAccessRecord(userId, recordId, platformAdmin)) {
            throw new AccessDeniedException("Not authorized to view relationships for archive record: " + recordId);
        }
        ViewerContext viewer = authorizationPort.buildViewerContext(userId, platformAdmin);
        return repository.findAuthorizedRelationshipsForRecord(viewer, recordId);
    }

    public CulturalRelationship getRelationship(UUID userId, boolean platformAdmin, UUID relationshipId) {
        authorizationPort.assertUserActive(userId);
        CulturalRelationship rel = repository.findRelationshipById(relationshipId)
            .orElseThrow(() -> new DiscoveryNotFoundException("Cultural relationship not found: " + relationshipId));
        if (!authorizationPort.canAccessRecord(userId, rel.sourceRecordId(), platformAdmin)
            || !authorizationPort.canAccessRecord(userId, rel.targetRecordId(), platformAdmin)) {
            throw new AccessDeniedException("Not authorized to view this cultural relationship");
        }
        return rel;
    }

    @Transactional
    public CulturalRelationship proposeRelationship(
        UUID userId,
        boolean platformAdmin,
        UUID sourceRecordId,
        UUID targetRecordId,
        CulturalRelationshipType relationshipType,
        String description,
        List<Map<String, Object>> supportingReferences
    ) {
        authorizationPort.assertRecordPermission(userId, sourceRecordId, "discovery.relationship.propose", platformAdmin);
        if (!authorizationPort.canAccessRecord(userId, targetRecordId, platformAdmin)) {
            throw new AccessDeniedException("Not authorized to reference target archive record");
        }
        if (sourceRecordId.equals(targetRecordId)) {
            throw new IllegalArgumentException("Source and target records must be distinct");
        }
        if (relationshipType == null) {
            throw new IllegalArgumentException("relationshipType is required");
        }
        if (supportingReferences == null || supportingReferences.isEmpty()) {
            throw new IllegalArgumentException("At least one supporting source reference is required to propose a cultural relationship");
        }

        Instant now = Instant.now();
        UUID relId = UUID.randomUUID();
        List<CulturalRelationshipEvidence> evidence = supportingReferences.stream()
            .map(ref -> new CulturalRelationshipEvidence(
                UUID.randomUUID(),
                relId,
                sourceRecordId,
                parseUuid(ref.get("knowledgeDocumentId")),
                parseUuid(ref.get("knowledgeChunkId")),
                ref,
                now
            ))
            .toList();

        CulturalRelationship rel = new CulturalRelationship(
            relId,
            sourceRecordId,
            null,
            targetRecordId,
            null,
            relationshipType,
            description,
            ReviewStatus.UNDER_REVIEW,
            userId,
            null,
            null,
            null,
            evidence,
            now,
            now
        );
        CulturalRelationship saved = repository.saveRelationship(rel);
        repository.recordAuditLog(null, userId, "CULTURAL_RELATIONSHIP_PROPOSED", "CULTURAL_RELATIONSHIP", saved.id(),
            "{\"type\":\"" + relationshipType.name() + "\"}");
        return saved;
    }

    @Transactional
    public CulturalRelationship reviewRelationship(
        UUID reviewerId,
        boolean platformAdmin,
        UUID relationshipId,
        ReviewStatus decision,
        String reviewNotes
    ) {
        CulturalRelationship existing = repository.findRelationshipById(relationshipId)
            .orElseThrow(() -> new DiscoveryNotFoundException("Cultural relationship not found: " + relationshipId));

        authorizationPort.assertRecordPermission(reviewerId, existing.sourceRecordId(), "discovery.relationship.review", platformAdmin);

        if (existing.createdBy() != null && existing.createdBy().equals(reviewerId) && !platformAdmin) {
            throw new AccessDeniedException("Proposer cannot self-approve a cultural relationship");
        }
        if (decision == null || decision == ReviewStatus.UNDER_REVIEW || decision == ReviewStatus.UNREVIEWED) {
            throw new IllegalArgumentException("Review decision must be SUPPORTED, PARTIALLY_SUPPORTED, CONFLICTING, or REJECTED");
        }
        if (existing.relationshipType() == CulturalRelationshipType.ORIGINATED_IN
            && decision == ReviewStatus.SUPPORTED
            && (existing.evidence() == null || existing.evidence().isEmpty())) {
            throw new DiscoveryConflictException("ORIGINATED_IN claims cannot be approved as SUPPORTED without attached archival evidence");
        }

        CulturalRelationship updated = new CulturalRelationship(
            existing.id(),
            existing.sourceRecordId(),
            existing.sourceRecordTitle(),
            existing.targetRecordId(),
            existing.targetRecordTitle(),
            existing.relationshipType(),
            existing.description(),
            decision,
            existing.createdBy(),
            reviewerId,
            Instant.now(),
            reviewNotes,
            existing.evidence(),
            existing.createdAt(),
            Instant.now()
        );
        CulturalRelationship saved = repository.saveRelationship(updated);
        repository.recordAuditLog(null, reviewerId, "CULTURAL_RELATIONSHIP_REVIEWED", "CULTURAL_RELATIONSHIP", saved.id(),
            "{\"decision\":\"" + decision.name() + "\"}");
        return saved;
    }

    private UUID parseUuid(Object val) {
        if (val == null) return null;
        try {
            return UUID.fromString(String.valueOf(val));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
