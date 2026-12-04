package com.echoarchive.search.infrastructure.adapters;

import com.echoarchive.search.domain.model.KnowledgeDocument;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.port.KnowledgeSourceAdapter;
import com.echoarchive.search.domain.port.TextNormalizer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;

/**
 * Extracts publishable verification assessments and verified claims only.
 * Never indexes confidential evidence notes or rejected/unverified claims.
 */
@Component
public class VerificationAssessmentSourceAdapter implements KnowledgeSourceAdapter {

    private final JdbcTemplate jdbcTemplate;
    private final TextNormalizer normalizer;
    private final ProvenanceLookupHelper provenanceLookup;

    public VerificationAssessmentSourceAdapter(
        JdbcTemplate jdbcTemplate,
        TextNormalizer normalizer,
        ProvenanceLookupHelper provenanceLookup
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.normalizer = normalizer;
        this.provenanceLookup = provenanceLookup;
    }

    @Override
    public KnowledgeSourceType sourceType() {
        return KnowledgeSourceType.VERIFICATION_ASSESSMENT;
    }

    @Override
    public Optional<KnowledgeDocument> extractById(UUID sourceId, UUID indexVersionId) {
        return queryVerificationCases("WHERE vc.id = ?", indexVersionId, sourceId).stream().findFirst();
    }

    @Override
    public List<KnowledgeDocument> extractByArchiveRecord(UUID archiveRecordId, UUID indexVersionId) {
        return queryVerificationCases("WHERE vc.archive_record_id = ?", indexVersionId, archiveRecordId);
    }

    @Override
    public List<KnowledgeDocument> extractAllCandidates(UUID organizationId, UUID indexVersionId) {
        if (organizationId != null) {
            return queryVerificationCases("WHERE vc.organization_id = ?", indexVersionId, organizationId);
        }
        return queryVerificationCases("", indexVersionId);
    }

    private List<KnowledgeDocument> queryVerificationCases(String whereClause, UUID indexVersionId, Object... args) {
        String sql = """
            SELECT vc.id AS case_id, vc.organization_id, vc.archive_record_id, vc.claim_id, vc.status AS case_status,
                   vd.decision, vd.rationale,
                   ec.claim_type, ec.claim_content,
                   ar.collection_id, ar.category_id, ar.title, ar.visibility, ar.status AS record_status,
                   COALESCE(l.code, 'en') AS language_code
            FROM verification_cases vc
            JOIN archive_records ar ON ar.id = vc.archive_record_id
            LEFT JOIN languages l ON l.id = ar.primary_language_id
            LEFT JOIN verification_decisions vd ON vd.verification_case_id = vc.id
            LEFT JOIN evidence_claims ec ON ec.id = vc.claim_id
            """ + whereClause;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            UUID caseId = UUID.fromString(rs.getString("case_id"));
            UUID recordId = UUID.fromString(rs.getString("archive_record_id"));
            String decision = rs.getString("decision");
            String claimContent = rs.getString("claim_content");
            String rationale = rs.getString("rationale");

            StringBuilder raw = new StringBuilder();
            if (claimContent != null && !claimContent.isBlank()) {
                raw.append("Verified Claim (").append(Objects.toString(rs.getString("claim_type"), "GENERAL")).append("): ")
                    .append(claimContent.trim());
            }
            if (decision != null) {
                if (raw.length() > 0) raw.append("\n\n");
                raw.append("Verification Decision: ").append(decision);
            }
            if (rationale != null && !rationale.isBlank()) {
                raw.append("\n").append(rationale.trim());
            }

            boolean publishable = "PUBLISHED".equalsIgnoreCase(rs.getString("record_status"))
                && "DECISION_RECORDED".equalsIgnoreCase(rs.getString("case_status"))
                && "VERIFIED".equalsIgnoreCase(decision);
            String effectiveStatus = publishable ? "DECISION_RECORDED" : "UNPUBLISHED";

            String rawContent = raw.toString();
            String normalized = normalizer.normalize(rawContent);
            String title = Objects.toString(rs.getString("title"), "Verification Assessment") + " — Verification";
            Map<String, Object> metadata = new LinkedHashMap<>();
            if (rs.getString("claim_id") != null) metadata.put("claimId", rs.getString("claim_id"));
            if (decision != null) metadata.put("decision", decision);

            return new KnowledgeDocument(
                null,
                indexVersionId,
                KnowledgeSourceType.VERIFICATION_ASSESSMENT,
                caseId,
                1,
                recordId,
                UUID.fromString(rs.getString("collection_id")),
                UUID.fromString(rs.getString("organization_id")),
                rs.getString("category_id") != null ? UUID.fromString(rs.getString("category_id")) : null,
                rs.getString("language_code"),
                title,
                normalizer.normalize(title),
                rawContent,
                normalized,
                normalizer.sha256(normalized),
                normalizer.version(),
                rs.getString("visibility"),
                effectiveStatus,
                KnowledgeDocument.EligibilityStatus.ELIGIBLE,
                provenanceLookup.loadForRecord(recordId),
                metadata,
                Instant.now(),
                Instant.now()
            );
        }, args);
    }
}
