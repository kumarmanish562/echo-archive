package com.echoarchive.discoveryintelligence.application.pathway;

import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.*;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceAuthorizationPort;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

/**
 * Guided research pathway creation, authorized viewing, and structured Markdown export.
 * Revalidates access on every node before returning or exporting a pathway.
 */
@Service
public class ResearchPathwayService {

    private final DiscoveryIntelligenceRepository repository;
    private final DiscoveryIntelligenceAuthorizationPort authorizationPort;

    public ResearchPathwayService(
        DiscoveryIntelligenceRepository repository,
        DiscoveryIntelligenceAuthorizationPort authorizationPort
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
    }

    public List<ResearchPathwaySummary> listVisiblePathways(UUID userId, boolean platformAdmin, int limit) {
        if (userId != null) {
            authorizationPort.assertUserActive(userId);
        }
        return repository.findVisibleResearchPathways(userId, platformAdmin, Math.min(50, Math.max(1, limit)));
    }

    public ResearchPathway getAuthorizedPathway(UUID userId, boolean platformAdmin, UUID pathwayId) {
        if (userId != null) {
            authorizationPort.assertUserActive(userId);
        }
        ResearchPathway pathway = repository.findResearchPathwayById(pathwayId)
            .orElseThrow(() -> new IllegalArgumentException("Research pathway not found: " + pathwayId));

        assertPathwayVisibleToUser(userId, platformAdmin, pathway);

        // Live access filtering of nodes so revoked archive records are never exposed
        List<PathwayNode> allowedNodes = pathway.nodes().stream()
            .filter(n -> authorizationPort.isRecordViewable(userId, n.archiveRecordId(), platformAdmin))
            .toList();
        Set<UUID> allowedNodeIds = new HashSet<>();
        for (PathwayNode node : allowedNodes) {
            allowedNodeIds.add(node.id());
        }
        List<PathwayEdge> allowedEdges = pathway.edges().stream()
            .filter(e -> allowedNodeIds.contains(e.sourceNodeId()) && allowedNodeIds.contains(e.targetNodeId()))
            .toList();

        return new ResearchPathway(
            pathway.id(),
            pathway.ownerUserId(),
            pathway.organizationId(),
            pathway.title(),
            pathway.description(),
            pathway.rootRecordId(),
            pathway.visibility(),
            pathway.filters(),
            allowedNodes,
            allowedEdges,
            pathway.createdAt(),
            pathway.updatedAt()
        );
    }

    @Transactional
    public ResearchPathway createPathway(
        UUID userId,
        boolean platformAdmin,
        String title,
        String description,
        UUID rootRecordId,
        PathwayVisibility visibility,
        Map<String, Object> filters,
        List<PathwayNodeInput> nodeInputs,
        List<PathwayEdgeInput> edgeInputs
    ) {
        authorizationPort.assertPermission(userId, null, "discovery_intelligence.pathway.manage", platformAdmin);
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Pathway title is required");
        }
        if (rootRecordId != null && !authorizationPort.isRecordViewable(userId, rootRecordId, platformAdmin)) {
            throw new AccessDeniedException("Not authorized to reference root archive record: " + rootRecordId);
        }
        if (nodeInputs == null || nodeInputs.isEmpty()) {
            throw new IllegalArgumentException("Pathway must include at least one archive record step");
        }

        UUID pathwayId = UUID.randomUUID();
        List<UUID> recordIds = nodeInputs.stream().map(PathwayNodeInput::archiveRecordId).toList();
        for (UUID recId : recordIds) {
            if (!authorizationPort.isRecordViewable(userId, recId, platformAdmin)) {
                throw new AccessDeniedException("Not authorized to include archive record in pathway: " + recId);
            }
        }
        Map<UUID, ArchiveCandidateMetadata> metaMap = repository.findArchiveRecordMetadataByIds(recordIds);

        UUID inferredOrgId = null;
        List<PathwayNode> nodes = new ArrayList<>();
        Map<Integer, UUID> nodeIdByStep = new HashMap<>();
        int step = 1;
        for (PathwayNodeInput in : nodeInputs) {
            int stepOrder = in.stepOrder() != null ? in.stepOrder() : step++;
            ArchiveCandidateMetadata meta = metaMap.get(in.archiveRecordId());
            if (meta == null) {
                throw new IllegalArgumentException("Archive record not found: " + in.archiveRecordId());
            }
            if (inferredOrgId == null) {
                inferredOrgId = meta.organizationId();
            }
            UUID nodeId = UUID.randomUUID();
            nodeIdByStep.put(stepOrder, nodeId);
            nodes.add(new PathwayNode(
                nodeId,
                meta.archiveRecordId(),
                in.entityId(),
                meta.title(),
                meta.originalLanguage(),
                meta.region(),
                meta.historicalPeriodName(),
                stepOrder,
                in.note()
            ));
        }

        List<PathwayEdge> edges = new ArrayList<>();
        if (edgeInputs != null) {
            for (PathwayEdgeInput ein : edgeInputs) {
                UUID sourceNodeId = nodeIdByStep.get(ein.fromStepOrder());
                UUID targetNodeId = nodeIdByStep.get(ein.toStepOrder());
                if (sourceNodeId == null || targetNodeId == null) {
                    throw new IllegalArgumentException("Pathway edge references unknown step order");
                }
                edges.add(new PathwayEdge(
                    UUID.randomUUID(),
                    sourceNodeId,
                    targetNodeId,
                    ein.relationshipId(),
                    ein.relationshipType() != null ? ein.relationshipType() : KnowledgeRelationshipType.RELATED_TO,
                    ein.evidenceReferences() != null ? ein.evidenceReferences() : List.of()
                ));
            }
        }

        Instant now = Instant.now();
        ResearchPathway toSave = new ResearchPathway(
            pathwayId,
            userId,
            inferredOrgId,
            title.trim(),
            description,
            rootRecordId != null ? rootRecordId : nodes.get(0).archiveRecordId(),
            visibility != null ? visibility : PathwayVisibility.PRIVATE,
            filters != null ? filters : Map.of(),
            nodes,
            edges,
            now,
            now
        );
        return repository.saveResearchPathway(toSave);
    }

    @Transactional
    public void deletePathway(UUID userId, boolean platformAdmin, UUID pathwayId) {
        authorizationPort.assertPermission(userId, null, "discovery_intelligence.pathway.manage", platformAdmin);
        ResearchPathway existing = repository.findResearchPathwayById(pathwayId)
            .orElseThrow(() -> new IllegalArgumentException("Research pathway not found: " + pathwayId));
        if (!platformAdmin && !userId.equals(existing.ownerUserId())) {
            throw new AccessDeniedException("Only pathway owner or platform admin can delete this pathway");
        }
        repository.deleteResearchPathway(pathwayId);
    }

    public String exportSummaryMarkdown(UUID userId, boolean platformAdmin, UUID pathwayId) {
        ResearchPathway pathway = getAuthorizedPathway(userId, platformAdmin, pathwayId);
        StringBuilder sb = new StringBuilder();
        sb.append("# Research Pathway: ").append(pathway.title()).append("\n\n");
        if (pathway.description() != null && !pathway.description().isBlank()) {
            sb.append(pathway.description()).append("\n\n");
        }
        sb.append("_Notice: Connected records represent documented associations for exploration, ")
            .append("not automatic shared historical origin._\n\n");
        sb.append("## Pathway Steps\n\n");
        for (PathwayNode node : pathway.nodes()) {
            sb.append(node.stepOrder()).append(". **").append(node.title()).append("** (`")
                .append(node.originalLanguage()).append("`");
            if (node.region() != null) {
                sb.append(", ").append(node.region());
            }
            if (node.historicalPeriodName() != null) {
                sb.append(", ").append(node.historicalPeriodName());
            }
            sb.append(")");
            if (node.note() != null && !node.note().isBlank()) {
                sb.append(" — ").append(node.note());
            }
            sb.append("\n");
        }
        if (!pathway.edges().isEmpty()) {
            sb.append("\n## Documented Connections\n\n");
            for (PathwayEdge edge : pathway.edges()) {
                sb.append("- ").append(edge.relationshipType()).append(" (evidence count: ")
                    .append(edge.evidenceReferences().size()).append(")\n");
            }
        }
        return sb.toString();
    }

    private void assertPathwayVisibleToUser(UUID userId, boolean platformAdmin, ResearchPathway pathway) {
        if (platformAdmin || pathway.visibility() == PathwayVisibility.PUBLIC) {
            return;
        }
        if (userId != null && userId.equals(pathway.ownerUserId())) {
            return;
        }
        if (pathway.visibility() == PathwayVisibility.ORGANIZATION
            && userId != null
            && pathway.organizationId() != null
            && authorizationPort.isOrganizationMember(userId, pathway.organizationId())) {
            return;
        }
        throw new AccessDeniedException("Not authorized to access research pathway: " + pathway.id());
    }

    public record PathwayNodeInput(
        UUID archiveRecordId,
        UUID entityId,
        Integer stepOrder,
        String note
    ) {}

    public record PathwayEdgeInput(
        int fromStepOrder,
        int toStepOrder,
        UUID relationshipId,
        KnowledgeRelationshipType relationshipType,
        List<EvidenceRef> evidenceReferences
    ) {}
}
