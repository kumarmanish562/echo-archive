package com.echoarchive.search.domain.service;

import com.echoarchive.search.domain.model.KnowledgeDocument;
import com.echoarchive.search.domain.model.SearchSourcePolicy;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * Enforces source eligibility, cultural rights, and AI indexing permissions
 * BEFORE any content enters normalization, chunking, or vector generation.
 */
@Service
public class IndexingEligibilityService {

    private static final Set<String> ELIGIBLE_RECORD_STATUSES = Set.of("PUBLISHED");
    private static final Set<String> ELIGIBLE_LINGUISTIC_STATUSES = Set.of("APPROVED", "PUBLISHED");
    private static final Set<String> ELIGIBLE_VERIFICATION_STATUSES = Set.of("DECISION_RECORDED", "APPROVED");
    private static final Set<String> EXCLUDED_VISIBILITIES = Set.of("PRIVATE", "CONFIDENTIAL", "RESTRICTED_ADMIN");

    public KnowledgeDocument.EligibilityStatus evaluate(KnowledgeDocument doc, SearchSourcePolicy policy) {
        if (policy != null) {
            if (!policy.aiIndexingAllowed()) {
                return KnowledgeDocument.EligibilityStatus.EXCLUDED_POLICY;
            }
            if (policy.culturalSensitivity() == SearchSourcePolicy.CulturalSensitivity.SACRED_RESTRICTED
                || policy.culturalSensitivity() == SearchSourcePolicy.CulturalSensitivity.CONFIDENTIAL) {
                return KnowledgeDocument.EligibilityStatus.EXCLUDED_CULTURAL_RIGHTS;
            }
        }

        String visibility = doc.visibility() == null ? "" : doc.visibility().toUpperCase();
        if (EXCLUDED_VISIBILITIES.contains(visibility)) {
            return KnowledgeDocument.EligibilityStatus.EXCLUDED_VISIBILITY;
        }
        // Restricted cultural material must never enter a public search index without explicit policy
        if ("RESTRICTED".equals(visibility) && policy != null && policy.publicSearchAllowed()) {
            return KnowledgeDocument.EligibilityStatus.EXCLUDED_CULTURAL_RIGHTS;
        }

        String status = doc.sourceStatus() == null ? "" : doc.sourceStatus().toUpperCase();
        boolean statusEligible = switch (doc.sourceType()) {
            case ARCHIVE_DESCRIPTION, PDF_DOCUMENT, MEDIA_TRANSCRIPT -> ELIGIBLE_RECORD_STATUSES.contains(status);
            case TRANSCRIPTION_SEGMENT, TRANSLATION, TERMINOLOGY_ENTRY -> ELIGIBLE_LINGUISTIC_STATUSES.contains(status);
            case VERIFICATION_ASSESSMENT -> ELIGIBLE_VERIFICATION_STATUSES.contains(status);
        };

        if (!statusEligible) {
            return KnowledgeDocument.EligibilityStatus.EXCLUDED_STATUS;
        }

        if (doc.rawContent() == null || doc.rawContent().isBlank()) {
            return KnowledgeDocument.EligibilityStatus.EXCLUDED_STATUS;
        }

        return KnowledgeDocument.EligibilityStatus.ELIGIBLE;
    }

    public boolean isEligible(KnowledgeDocument doc, SearchSourcePolicy policy) {
        return evaluate(doc, policy) == KnowledgeDocument.EligibilityStatus.ELIGIBLE;
    }
}
