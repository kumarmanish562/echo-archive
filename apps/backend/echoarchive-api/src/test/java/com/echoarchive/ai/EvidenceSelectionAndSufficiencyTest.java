package com.echoarchive.ai;

import com.echoarchive.ai.config.AiProperties;
import com.echoarchive.ai.domain.model.Evidence;
import com.echoarchive.ai.domain.model.EvidenceSufficiency;
import com.echoarchive.ai.domain.port.AiAuthorizationPort;
import com.echoarchive.ai.domain.port.QuestionUnderstanding;
import com.echoarchive.ai.domain.service.EvidenceSelectionService;
import com.echoarchive.ai.domain.service.EvidenceSufficiencyService;
import com.echoarchive.search.domain.model.KnowledgeChunk;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.model.ProvenanceSummary;
import com.echoarchive.search.domain.model.SourceReference;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class EvidenceSelectionAndSufficiencyTest {

    @Test
    void excludesUnauthorizedDraftAndDuplicateChunksWhilePreservingDistinctSources() {
        UUID allowedChunk = UUID.randomUUID();
        UUID blockedChunk = UUID.randomUUID();
        UUID recA = UUID.randomUUID();

        AiAuthorizationPort auth = new AiAuthorizationPort() {
            @Override public boolean isPlatformAdmin(Authentication a) { return false; }
            @Override public void assertUserActive(UUID u) {}
            @Override public boolean hasAiPermissionForOrganization(UUID u, UUID o, boolean p) { return true; }
            @Override public void assertCanAdministerAi(UUID u, UUID o, boolean p) {}
            @Override public boolean isEvidencePermittedForAi(Evidence e, UUID u, boolean p) {
                return !blockedChunk.equals(e.chunkId());
            }
            @Override public List<KnowledgeChunk> revalidateAndFetchSourceChunks(KnowledgeSourceType s, UUID i, UUID u, boolean p) { return List.of(); }
        };

        AiProperties props = new AiProperties();
        props.setMaxEvidenceItems(5);
        EvidenceSelectionService service = new EvidenceSelectionService(auth, props);

        List<Evidence> raw = List.of(
            ev(allowedChunk, recA, "PUBLISHED", "VERIFIED", "Hareli festival honors agrarian tools and green paddy fields.", 0.88),
            ev(UUID.randomUUID(), recA, "PUBLISHED", "VERIFIED", "Hareli festival honors agrarian tools and green paddy fields.", 0.85),
            ev(blockedChunk, UUID.randomUUID(), "PUBLISHED", "VERIFIED", "Restricted secret ritual text.", 0.99),
            ev(UUID.randomUUID(), UUID.randomUUID(), "DRAFT", "UNVERIFIED", "Unpublished contributor notes.", 0.90)
        );

        List<Evidence> selected = service.select(raw, UUID.randomUUID(), false);
        assertEquals(1, selected.size());
        assertEquals(allowedChunk, selected.get(0).chunkId());
        assertEquals("evidence-1", selected.get(0).evidenceId());
    }

    @Test
    void detectsInsufficientRestrictedConflictingAndPartialStates() {
        EvidenceSufficiencyService suf = new EvidenceSufficiencyService();
        QuestionUnderstanding qu = new QuestionUnderstanding(
            "en", "en", QuestionUnderstanding.Intent.CULTURAL_EXPLANATION, List.of("hareli"), List.of("hareli"), false, true, false
        );

        assertEquals(EvidenceSufficiency.Status.INSUFFICIENT, suf.assess(qu, List.of(), false).status());
        assertEquals(EvidenceSufficiency.Status.RESTRICTED, suf.assess(qu, List.of(), true).status());

        Evidence a = ev(UUID.randomUUID(), UUID.randomUUID(), "PUBLISHED", "VERIFIED", "Tradition A dates back to 1800 in Surguja.", 0.8);
        Evidence b = ev(UUID.randomUUID(), UUID.randomUUID(), "PUBLISHED", "DISPUTED", "Contrary to archival surveys, Tradition A originated much earlier.", 0.78);
        assertEquals(EvidenceSufficiency.Status.CONFLICTING, suf.assess(qu, List.of(a, b), false).status());

        QuestionUnderstanding cmp = new QuestionUnderstanding(
            "en", "en", QuestionUnderstanding.Intent.COMPARISON, List.of("a", "b"), List.of("compare a and b"), false, true, false
        );
        assertEquals(EvidenceSufficiency.Status.PARTIAL, suf.assess(cmp, List.of(a), false).status());
        assertEquals(EvidenceSufficiency.Status.SUFFICIENT, suf.assess(qu, List.of(a), false).status());
    }

    private Evidence ev(UUID chunkId, UUID recId, String status, String provStatus, String excerpt, double score) {
        UUID srcId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        return new Evidence(
            "cand", null, UUID.randomUUID(), recId, chunkId, orgId, UUID.randomUUID(),
            KnowledgeSourceType.ARCHIVE_DESCRIPTION, srcId, 1, "en", "Title", excerpt,
            new SourceReference(KnowledgeSourceType.ARCHIVE_DESCRIPTION, srcId, 1, recId, null, orgId, "en", 1, null, null, null, 0, null, null, null, "#p=0"),
            provStatus, status, score, 1, "hash-" + chunkId, false,
            new ProvenanceSummary("ARCHIVE", "Title", "Org", "OPEN", provStatus, 0.9, Instant.now(), Map.of())
        );
    }
}
