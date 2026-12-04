package com.echoarchive.search;

import com.echoarchive.search.domain.model.KnowledgeDocument;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.model.ProvenanceSummary;
import com.echoarchive.search.domain.model.SearchSourcePolicy;
import com.echoarchive.search.domain.service.IndexingEligibilityService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class IndexingEligibilityServiceTest {

    private final IndexingEligibilityService service = new IndexingEligibilityService();

    @Test
    void rejectsSacredRestrictedAndConfidentialAndAiDisabledPolicies() {
        KnowledgeDocument doc = sampleDoc(KnowledgeSourceType.ARCHIVE_DESCRIPTION, "PUBLIC", "PUBLISHED");

        SearchSourcePolicy sacred = policy(true, false, SearchSourcePolicy.CulturalSensitivity.SACRED_RESTRICTED);
        assertEquals(KnowledgeDocument.EligibilityStatus.EXCLUDED_CULTURAL_RIGHTS, service.evaluate(doc, sacred));

        SearchSourcePolicy aiDisabled = policy(false, true, SearchSourcePolicy.CulturalSensitivity.STANDARD);
        assertEquals(KnowledgeDocument.EligibilityStatus.EXCLUDED_POLICY, service.evaluate(doc, aiDisabled));
    }

    @Test
    void rejectsDraftTranscriptionsAndUnapprovedTranslationsAndPrivateNotes() {
        assertEquals(
            KnowledgeDocument.EligibilityStatus.EXCLUDED_STATUS,
            service.evaluate(sampleDoc(KnowledgeSourceType.TRANSCRIPTION_SEGMENT, "PUBLIC", "DRAFT_READY"), null)
        );
        assertEquals(
            KnowledgeDocument.EligibilityStatus.EXCLUDED_STATUS,
            service.evaluate(sampleDoc(KnowledgeSourceType.TRANSLATION, "PUBLIC", "IN_REVIEW"), null)
        );
        assertEquals(
            KnowledgeDocument.EligibilityStatus.EXCLUDED_VISIBILITY,
            service.evaluate(sampleDoc(KnowledgeSourceType.ARCHIVE_DESCRIPTION, "PRIVATE", "PUBLISHED"), null)
        );
    }

    @Test
    void rejectsRestrictedMaterialMarkedForPublicSearch() {
        KnowledgeDocument restrictedDoc = sampleDoc(KnowledgeSourceType.ARCHIVE_DESCRIPTION, "RESTRICTED", "PUBLISHED");
        SearchSourcePolicy publicPolicy = policy(true, true, SearchSourcePolicy.CulturalSensitivity.STANDARD);
        assertEquals(KnowledgeDocument.EligibilityStatus.EXCLUDED_CULTURAL_RIGHTS, service.evaluate(restrictedDoc, publicPolicy));

        SearchSourcePolicy orgOnlyPolicy = policy(true, false, SearchSourcePolicy.CulturalSensitivity.COMMUNITY_ONLY);
        assertEquals(KnowledgeDocument.EligibilityStatus.ELIGIBLE, service.evaluate(restrictedDoc, orgOnlyPolicy));
    }

    @Test
    void allowsPublishedArchiveDescriptionsAndApprovedTranscriptions() {
        assertTrue(service.isEligible(sampleDoc(KnowledgeSourceType.ARCHIVE_DESCRIPTION, "PUBLIC", "PUBLISHED"), null));
        assertTrue(service.isEligible(sampleDoc(KnowledgeSourceType.TRANSCRIPTION_SEGMENT, "ORGANIZATION", "APPROVED"), null));
        assertTrue(service.isEligible(sampleDoc(KnowledgeSourceType.TERMINOLOGY_ENTRY, "ORGANIZATION", "APPROVED"), null));
        assertTrue(service.isEligible(sampleDoc(KnowledgeSourceType.VERIFICATION_ASSESSMENT, "PUBLIC", "DECISION_RECORDED"), null));
    }

    private KnowledgeDocument sampleDoc(KnowledgeSourceType type, String visibility, String status) {
        return new KnowledgeDocument(
            UUID.randomUUID(), UUID.randomUUID(), type, UUID.randomUUID(), 1,
            UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
            "hi", "Title", "Title", "Content", "Content", "h", "v1",
            visibility, status, KnowledgeDocument.EligibilityStatus.ELIGIBLE,
            ProvenanceSummary.empty(), Map.of(), Instant.now(), Instant.now()
        );
    }

    private SearchSourcePolicy policy(boolean aiAllowed, boolean publicAllowed, SearchSourcePolicy.CulturalSensitivity sensitivity) {
        return new SearchSourcePolicy(
            UUID.randomUUID(), KnowledgeSourceType.ARCHIVE_DESCRIPTION, UUID.randomUUID(),
            UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
            aiAllowed, publicAllowed, sensitivity, "policy", UUID.randomUUID(), Instant.now(), Instant.now()
        );
    }
}
