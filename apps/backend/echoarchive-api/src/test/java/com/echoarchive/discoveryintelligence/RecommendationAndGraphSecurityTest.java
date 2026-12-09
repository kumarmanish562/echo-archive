package com.echoarchive.discoveryintelligence;

import com.echoarchive.discoveryintelligence.application.graph.KnowledgeGraphTraversalService;
import com.echoarchive.discoveryintelligence.application.graph.RelationshipGovernanceService;
import com.echoarchive.discoveryintelligence.application.pathway.ResearchPathwayService;
import com.echoarchive.discoveryintelligence.application.pathway.ResearchPathwayService.PathwayNodeInput;
import com.echoarchive.discoveryintelligence.application.personalization.DiscoveryProfileService;
import com.echoarchive.discoveryintelligence.application.recommendation.RecommendationService;
import com.echoarchive.discoveryintelligence.application.recommendation.StructuredRecommendationExplainer;
import com.echoarchive.discoveryintelligence.application.recommendation.WeightedRecommendationRanker;
import com.echoarchive.discoveryintelligence.config.DiscoveryIntelligenceProperties;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.*;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceAuthorizationPort;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceRepository;
import com.echoarchive.discoveryintelligence.domain.port.RecommendationCandidateProvider;
import com.echoarchive.discoveryintelligence.infrastructure.cache.InMemoryDiscoveryIntelligenceCache;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RecommendationAndGraphSecurityTest {

    @Test
    void excludesRestrictedAndNonAiIndexedRecordsAndRespectsPersonalizationOptOut() {
        DiscoveryIntelligenceRepository repo = mock(DiscoveryIntelligenceRepository.class);
        DiscoveryIntelligenceAuthorizationPort auth = mock(DiscoveryIntelligenceAuthorizationPort.class);
        DiscoveryIntelligenceProperties props = new DiscoveryIntelligenceProperties();

        UUID userId = UUID.randomUUID();
        UUID contextId = UUID.randomUUID();
        UUID allowedId = UUID.randomUUID();
        UUID restrictedId = UUID.randomUUID();
        UUID noAiConsentId = UUID.randomUUID();

        // User opted OUT of personalization
        when(repo.findDiscoveryProfile(userId)).thenReturn(Optional.of(
            new DiscoveryProfile(userId, List.of("hne"), List.of("Bastar"), List.of(), List.of(), List.of("FOLK_MUSIC"), "HYBRID", false, false, Instant.now())
        ));
        when(repo.findActiveRankingWeights()).thenReturn(new RankingWeights("default-v1", 0.35, 0.25, 0.15, 0.10, 0.08, 0.07, 3, true));

        when(auth.isRecordViewable(userId, contextId, false)).thenReturn(true);
        when(auth.isRecordDiscoverableForAi(userId, allowedId, false)).thenReturn(true);
        when(auth.isRecordDiscoverableForAi(userId, restrictedId, false)).thenReturn(false);
        when(auth.isRecordDiscoverableForAi(userId, noAiConsentId, false)).thenReturn(false);
        when(auth.isRecordViewable(eq(userId), eq(allowedId), eq(false))).thenReturn(true);

        RecommendationCandidateProvider mockProvider = new RecommendationCandidateProvider() {
            @Override public String providerName() { return "test-provider"; }
            @Override public List<RecommendationCandidate> generateCandidates(RecommendationRequest request, DiscoveryProfile profile) {
                assertNull(profile, "Opted-out profile must NOT be forwarded into personalized candidate generation");
                return List.of(
                    candidate(allowedId, "Permitted Folk Song"),
                    candidate(restrictedId, "Sacred Restricted Ritual"),
                    candidate(noAiConsentId, "Opted-Out Oral History")
                );
            }
        };

        RecommendationService service = new RecommendationService(
            List.of(mockProvider),
            new WeightedRecommendationRanker(),
            new StructuredRecommendationExplainer(),
            repo,
            auth,
            props,
            new InMemoryDiscoveryIntelligenceCache(props)
        );

        RecommendationResponse resp = service.recommend(new RecommendationRequest(
            userId, false, contextId, null, RecommendationCategory.RELATED_RECORDS,
            List.of(), List.of(), List.of(), List.of(), null, false, 10
        ));

        assertFalse(resp.personalized());
        assertEquals(1, resp.recommendations().size());
        assertEquals(allowedId, resp.recommendations().get(0).archiveRecordId());
    }

    @Test
    void graphTraversalHandlesCyclesEnforcesMaxDepthAndHidesUnauthorizedAndUnapprovedNodes() {
        DiscoveryIntelligenceRepository repo = mock(DiscoveryIntelligenceRepository.class);
        DiscoveryIntelligenceAuthorizationPort auth = mock(DiscoveryIntelligenceAuthorizationPort.class);
        DiscoveryIntelligenceProperties props = new DiscoveryIntelligenceProperties();
        props.setMaxGraphDepth(2);

        UUID userId = UUID.randomUUID();
        UUID root = UUID.randomUUID();
        UUID hop1Allowed = UUID.randomUUID();
        UUID hop1Secret = UUID.randomUUID();
        UUID hop2Allowed = UUID.randomUUID();
        UUID hop3BeyondMax = UUID.randomUUID();

        when(auth.isRecordViewable(userId, root, false)).thenReturn(true);
        when(auth.isRecordViewable(userId, hop1Allowed, false)).thenReturn(true);
        when(auth.isRecordViewable(userId, hop1Secret, false)).thenReturn(false);
        when(auth.isRecordViewable(userId, hop2Allowed, false)).thenReturn(true);
        when(auth.isRecordViewable(userId, hop3BeyondMax, false)).thenReturn(true);

        when(repo.findArchiveRecordMetadata(root)).thenReturn(Optional.of(meta(root, "Root Dance")));
        when(repo.findArchiveRecordMetadataByIds(anyList())).thenAnswer(inv -> {
            List<UUID> ids = inv.getArgument(0);
            Map<UUID, ArchiveCandidateMetadata> out = new HashMap<>();
            for (UUID id : ids) out.put(id, meta(id, "Node " + id.toString().substring(0, 4)));
            return out;
        });

        KnowledgeRelationship relRootHop1 = approvedRel(root, hop1Allowed);
        // Root connects to hop1Allowed (APPROVED), hop1Secret (APPROVED but denied), and unapproved proposal (PROPOSED - ignored)
        when(repo.findRelationshipsForRecord(root, true)).thenReturn(List.of(
            relRootHop1,
            approvedRel(root, hop1Secret),
            proposedRel(root, UUID.randomUUID())
        ));
        // Cycle back to root (same relationship UUID) + forward to hop2Allowed
        when(repo.findRelationshipsForRecord(hop1Allowed, true)).thenReturn(List.of(
            relRootHop1,
            approvedRel(hop1Allowed, hop2Allowed)
        ));
        when(repo.findRelationshipsForRecord(hop2Allowed, true)).thenReturn(List.of(
            approvedRel(hop2Allowed, hop3BeyondMax)
        ));

        KnowledgeGraphTraversalService graphService = new KnowledgeGraphTraversalService(repo, auth, props);
        // Request depth 5 -> clamped cleanly to maxGraphDepth=2
        RelationshipGraph graph = graphService.exploreGraph(userId, false, root, 5, null, null, null);

        assertEquals(2, graph.maxDepthEnforced());
        List<UUID> nodeIds = graph.nodes().stream().map(GraphNode::archiveRecordId).toList();
        assertTrue(nodeIds.containsAll(List.of(root, hop1Allowed, hop2Allowed)));
        assertFalse(nodeIds.contains(hop1Secret), "Unauthorized node must be omitted");
        assertFalse(nodeIds.contains(hop3BeyondMax), "Hop 3 must not be traversed past max depth 2");
        assertEquals(2, graph.edges().size());
        assertTrue(graph.provenancePolicyNote().contains("do not establish shared historical origin"));
    }

    @Test
    void governanceBlocksSelfApprovalAndRequiresStrongEvidenceAssessment() {
        DiscoveryIntelligenceRepository repo = mock(DiscoveryIntelligenceRepository.class);
        DiscoveryIntelligenceAuthorizationPort auth = mock(DiscoveryIntelligenceAuthorizationPort.class);

        UUID proposer = UUID.randomUUID();
        UUID reviewer = UUID.randomUUID();
        UUID src = UUID.randomUUID();
        UUID tgt = UUID.randomUUID();

        when(auth.isRecordViewable(eq(proposer), any(), eq(false))).thenReturn(true);
        when(repo.findArchiveRecordMetadata(src)).thenReturn(Optional.of(meta(src, "Source")));

        RelationshipGovernanceService governance = new RelationshipGovernanceService(repo, auth);

        // Strong relationship type INFLUENCED_BY rejects blank evidenceAssessment
        assertThrows(IllegalArgumentException.class, () -> governance.proposeRelationship(
            proposer, false, src, tgt, KnowledgeRelationshipType.INFLUENCED_BY,
            "Influence note", ProposalOrigin.AI_PROPOSED, 0.82, " ",
            List.of(Map.of("sourceRecordId", src.toString()))
        ));

        KnowledgeRelationship saved = new KnowledgeRelationship(
            UUID.randomUUID(), src, tgt, null, null, EntityType.ARCHIVE_RECORD, EntityType.ARCHIVE_RECORD,
            KnowledgeRelationshipType.ASSOCIATED_WITH, "Harvest association", RelationshipStatus.PROPOSED,
            ProposalOrigin.AI_PROPOSED, 0.77, "Shared motif", UUID.randomUUID(), proposer,
            null, null, null, List.of(new RelationshipEvidence(UUID.randomUUID(), UUID.randomUUID(), src, null, null, Map.of(), null, proposer, Instant.now())),
            Instant.now(), Instant.now()
        );
        when(repo.findRelationshipById(saved.id())).thenReturn(Optional.of(saved));

        // Self-approval by proposer must fail
        assertThrows(AccessDeniedException.class, () -> governance.reviewRelationship(
            proposer, false, saved.id(), RelationshipReviewDecision.APPROVE, "LGTM"
        ));

        // Independent reviewer succeeds
        when(repo.updateRelationshipStatus(saved.id(), RelationshipStatus.PROPOSED, RelationshipStatus.APPROVED, reviewer, "Verified against source"))
            .thenReturn(saved);
        assertDoesNotThrow(() -> governance.reviewRelationship(
            reviewer, false, saved.id(), RelationshipReviewDecision.APPROVE, "Verified against source"
        ));
    }

    @Test
    void profileBlocksSensitiveAttributesAndPathwayRevalidatesRevokedRecords() {
        DiscoveryIntelligenceRepository repo = mock(DiscoveryIntelligenceRepository.class);
        DiscoveryIntelligenceAuthorizationPort auth = mock(DiscoveryIntelligenceAuthorizationPort.class);

        UUID owner = UUID.randomUUID();
        UUID recA = UUID.randomUUID();
        UUID recBRevoked = UUID.randomUUID();

        DiscoveryProfileService profileService = new DiscoveryProfileService(repo, auth);
        assertThrows(IllegalArgumentException.class, () -> profileService.updateProfile(
            owner, false,
            new DiscoveryProfile(owner, List.of("hi"), List.of(), List.of(), List.of(), List.of("religion:xyz"), "HYBRID", true, false, Instant.now())
        ));

        ResearchPathway stored = new ResearchPathway(
            UUID.randomUUID(), owner, UUID.randomUUID(), "Dance to Instrument Pathway", "Desc",
            recA, PathwayVisibility.PUBLIC, Map.of(),
            List.of(
                new PathwayNode(UUID.randomUUID(), recA, null, "Visible Dance", "hne", "Bastar", "Modern", 1, null),
                new PathwayNode(UUID.randomUUID(), recBRevoked, null, "Revoked Drum", "hi", "Raipur", "Modern", 2, null)
            ),
            List.of(), Instant.now(), Instant.now()
        );
        when(repo.findResearchPathwayById(stored.id())).thenReturn(Optional.of(stored));
        when(repo.findArchiveRecordMetadataByIds(List.of(recA))).thenReturn(Map.of(recA, meta(recA, "Visible Dance")));
        when(repo.saveResearchPathway(any())).thenAnswer(inv -> inv.getArgument(0));
        when(auth.isRecordViewable(owner, recA, false)).thenReturn(true);
        when(auth.isRecordViewable(owner, recBRevoked, false)).thenReturn(false);

        ResearchPathwayService pathwayService = new ResearchPathwayService(repo, auth);
        ResearchPathway resolved = pathwayService.getAuthorizedPathway(owner, false, stored.id());
        assertEquals(1, resolved.nodes().size());
        assertEquals(recA, resolved.nodes().get(0).archiveRecordId());
        assertDoesNotThrow(() -> pathwayService.createPathway(owner, false, "P", null, recA, PathwayVisibility.PRIVATE, Map.of(),
            List.of(new PathwayNodeInput(recA, null, 1, "Start")), List.of()));
    }

    private ArchiveCandidateMetadata meta(UUID id, String title) {
        return new ArchiveCandidateMetadata(
            id, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Folklore",
            title, "Desc", "hi", "Devanagari", null, List.of(), "SOURCE_AVAILABLE",
            "Bastar", UUID.randomUUID(), "Modern Era", "PUBLIC", "PUBLISHED", true, Instant.now()
        );
    }

    private RecommendationCandidate candidate(UUID id, String title) {
        EvidenceRef ref = new EvidenceRef(id, "ARCHIVE_METADATA", "meta:" + id, null, null, null);
        return new RecommendationCandidate(
            meta(id, title), 0.85, 0.0, 0.7, 0.5, 0.5, 0.5,
            "ARCHIVE_METADATA", null, null,
            List.of(new CandidateSignal("SEMANTIC_SIMILARITY", 0.85, "Matched topic", List.of(ref))),
            List.of(ref)
        );
    }

    private KnowledgeRelationship approvedRel(UUID s, UUID t) {
        return new KnowledgeRelationship(
            UUID.randomUUID(), s, t, null, null, EntityType.ARCHIVE_RECORD, EntityType.ARCHIVE_RECORD,
            KnowledgeRelationshipType.ASSOCIATED_WITH, "Documented link", RelationshipStatus.ACTIVE,
            ProposalOrigin.HUMAN, 0.9, null, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
            Instant.now(), "Approved", List.of(), Instant.now(), Instant.now()
        );
    }

    private KnowledgeRelationship proposedRel(UUID s, UUID t) {
        return new KnowledgeRelationship(
            UUID.randomUUID(), s, t, null, null, EntityType.ARCHIVE_RECORD, EntityType.ARCHIVE_RECORD,
            KnowledgeRelationshipType.RELATED_TO, "Unreviewed AI guess", RelationshipStatus.PROPOSED,
            ProposalOrigin.AI_PROPOSED, 0.4, null, UUID.randomUUID(), UUID.randomUUID(), null,
            null, null, List.of(), Instant.now(), Instant.now()
        );
    }
}
