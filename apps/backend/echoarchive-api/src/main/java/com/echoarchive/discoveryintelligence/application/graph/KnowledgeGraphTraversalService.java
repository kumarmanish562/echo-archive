package com.echoarchive.discoveryintelligence.application.graph;

import com.echoarchive.discoveryintelligence.config.DiscoveryIntelligenceProperties;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.*;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceAuthorizationPort;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Bounded, cycle-safe, permission-checked knowledge graph traversal service.
 * Enforces live access validation at every hop, filters to APPROVED/ACTIVE relationships only,
 * and prevents unverified transitive historical claims.
 */
@Service
public class KnowledgeGraphTraversalService {

    private static final int HARD_MAX_NODES = 60;
    private static final String PROVENANCE_POLICY_NOTE =
        "Graph edges represent individually reviewed, evidence-backed relationships. "
            + "Multi-hop connections do not establish shared historical origin or automatic transitive truth.";

    private final DiscoveryIntelligenceRepository repository;
    private final DiscoveryIntelligenceAuthorizationPort authorizationPort;
    private final DiscoveryIntelligenceProperties properties;

    public KnowledgeGraphTraversalService(
        DiscoveryIntelligenceRepository repository,
        DiscoveryIntelligenceAuthorizationPort authorizationPort,
        DiscoveryIntelligenceProperties properties
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.properties = properties;
    }

    public RelationshipGraph exploreGraph(
        UUID userId,
        boolean platformAdmin,
        UUID rootRecordId,
        int requestedDepth,
        String regionFilter,
        String languageFilter,
        UUID historicalPeriodFilter
    ) {
        if (userId != null) {
            authorizationPort.assertUserActive(userId);
        }
        if (!authorizationPort.isRecordViewable(userId, rootRecordId, platformAdmin)) {
            throw new AccessDeniedException("Not authorized to explore knowledge graph for record: " + rootRecordId);
        }

        int maxDepth = Math.min(properties.getMaxGraphDepth(), Math.max(1, requestedDepth));
        ArchiveCandidateMetadata rootMeta = repository.findArchiveRecordMetadata(rootRecordId)
            .orElseThrow(() -> new IllegalArgumentException("Archive record not found: " + rootRecordId));

        Map<UUID, GraphNode> nodes = new LinkedHashMap<>();
        Map<UUID, GraphEdge> edges = new LinkedHashMap<>();
        Set<UUID> visited = new HashSet<>();
        Deque<UUID> queue = new ArrayDeque<>();
        Map<UUID, Integer> depths = new HashMap<>();

        nodes.put(rootRecordId, toNode(rootMeta, 0));
        visited.add(rootRecordId);
        depths.put(rootRecordId, 0);
        queue.add(rootRecordId);

        boolean truncated = false;

        while (!queue.isEmpty()) {
            UUID currentId = queue.poll();
            int currentDepth = depths.getOrDefault(currentId, 0);
            if (currentDepth >= maxDepth) {
                continue;
            }

            List<KnowledgeRelationship> rels = repository.findRelationshipsForRecord(currentId, true);
            List<UUID> neighborIds = rels.stream()
                .filter(r -> r.status().isDiscoverableForDiscovery())
                .map(r -> currentId.equals(r.sourceRecordId()) ? r.targetRecordId() : r.sourceRecordId())
                .filter(Objects::nonNull)
                .distinct()
                .toList();

            if (neighborIds.isEmpty()) {
                continue;
            }

            Map<UUID, ArchiveCandidateMetadata> neighborMetaMap = repository.findArchiveRecordMetadataByIds(neighborIds);

            for (KnowledgeRelationship rel : rels) {
                if (!rel.status().isDiscoverableForDiscovery()) {
                    continue;
                }
                UUID neighborId = currentId.equals(rel.sourceRecordId()) ? rel.targetRecordId() : rel.sourceRecordId();
                if (neighborId == null) {
                    continue;
                }
                ArchiveCandidateMetadata neighborMeta = neighborMetaMap.get(neighborId);
                if (neighborMeta == null) {
                    continue;
                }
                // Live authorization check on EVERY hop
                if (!authorizationPort.isRecordViewable(userId, neighborId, platformAdmin)) {
                    continue;
                }
                if (!matchesOptionalFilters(neighborMeta, regionFilter, languageFilter, historicalPeriodFilter)) {
                    continue;
                }

                if (!nodes.containsKey(neighborId)) {
                    if (nodes.size() >= HARD_MAX_NODES) {
                        truncated = true;
                        break;
                    }
                    nodes.put(neighborId, toNode(neighborMeta, currentDepth + 1));
                }

                List<EvidenceRef> permittedEvidence = rel.evidence().stream()
                    .filter(ev -> ev.sourceRecordId() == null
                        || authorizationPort.isRecordViewable(userId, ev.sourceRecordId(), platformAdmin))
                    .map(ev -> new EvidenceRef(
                        ev.sourceRecordId(),
                        "CULTURAL_RELATIONSHIP_EVIDENCE",
                        Optional.ofNullable(ev.sourceReference()).map(Object::toString).orElse(rel.id().toString()),
                        ev.knowledgeDocumentId(),
                        ev.knowledgeChunkId(),
                        ev.excerpt()
                    ))
                    .toList();

                edges.putIfAbsent(rel.id(), new GraphEdge(
                    rel.id(),
                    rel.sourceRecordId(),
                    rel.targetRecordId(),
                    rel.relationshipType(),
                    rel.status(),
                    rel.description(),
                    permittedEvidence,
                    rel.relationshipType().requiresStrongEvidence()
                        ? "Strong historical/derivative claim backed by cited archival evidence."
                        : "Documented contextual association."
                ));

                if (visited.add(neighborId) && currentDepth + 1 < maxDepth) {
                    depths.put(neighborId, currentDepth + 1);
                    queue.add(neighborId);
                }
            }
            if (truncated) {
                break;
            }
        }

        return new RelationshipGraph(
            rootRecordId,
            requestedDepth,
            maxDepth,
            truncated,
            PROVENANCE_POLICY_NOTE,
            List.copyOf(nodes.values()),
            List.copyOf(edges.values())
        );
    }

    private boolean matchesOptionalFilters(
        ArchiveCandidateMetadata meta,
        String regionFilter,
        String languageFilter,
        UUID historicalPeriodFilter
    ) {
        if (regionFilter != null && !regionFilter.isBlank()) {
            if (meta.region() == null || !meta.region().toLowerCase().contains(regionFilter.trim().toLowerCase())) {
                return false;
            }
        }
        if (languageFilter != null && !languageFilter.isBlank()) {
            if (meta.originalLanguage() == null || !meta.originalLanguage().equalsIgnoreCase(languageFilter.trim())) {
                return false;
            }
        }
        if (historicalPeriodFilter != null && !historicalPeriodFilter.equals(meta.historicalPeriodId())) {
            return false;
        }
        return true;
    }

    private GraphNode toNode(ArchiveCandidateMetadata meta, int hopDistance) {
        return new GraphNode(
            meta.archiveRecordId(),
            meta.archiveRecordId(),
            EntityType.ARCHIVE_RECORD,
            meta.title(),
            meta.originalLanguage(),
            meta.region(),
            meta.historicalPeriodName(),
            hopDistance
        );
    }
}
