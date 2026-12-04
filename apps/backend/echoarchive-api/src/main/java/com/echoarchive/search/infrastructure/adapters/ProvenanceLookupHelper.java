package com.echoarchive.search.infrastructure.adapters;

import com.echoarchive.search.domain.model.ProvenanceSummary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.util.Map;
import java.util.UUID;

/**
 * Loads latest provenance and verification status for an archive record.
 */
@Component
public class ProvenanceLookupHelper {

    private final JdbcTemplate jdbcTemplate;

    public ProvenanceLookupHelper(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public ProvenanceSummary loadForRecord(UUID archiveRecordId) {
        if (archiveRecordId == null) {
            return ProvenanceSummary.empty();
        }
        var provList = jdbcTemplate.query(
            """
            SELECT pr.source_type, pr.source_name, pr.attribution_statement, pr.rights_reference,
                   pr.confidence, pv.verified_at,
                   (
                       SELECT vd.decision FROM verification_cases vc
                       JOIN verification_decisions vd ON vd.verification_case_id = vc.id
                       WHERE vc.archive_record_id = pr.archive_record_id
                       ORDER BY vd.recorded_at DESC LIMIT 1
                   ) AS verification_decision
            FROM provenance_records pr
            LEFT JOIN provenance_verification pv ON pv.provenance_record_id = pr.id
            WHERE pr.archive_record_id = ?
            ORDER BY pr.updated_at DESC NULLS LAST, pr.created_at DESC
            LIMIT 1
            """,
            (rs, rowNum) -> {
                String decision = rs.getString("verification_decision");
                Timestamp verifiedTs = rs.getTimestamp("verified_at");
                String verStatus = decision != null ? decision : (verifiedTs != null ? "VERIFIED" : "UNVERIFIED");
                Double conf = rs.getObject("confidence") != null ? rs.getDouble("confidence") : null;
                return new ProvenanceSummary(
                    rs.getString("source_type"),
                    rs.getString("source_name"),
                    rs.getString("attribution_statement"),
                    rs.getString("rights_reference"),
                    verStatus,
                    conf,
                    verifiedTs != null ? verifiedTs.toInstant() : null,
                    Map.of()
                );
            },
            archiveRecordId
        );
        if (!provList.isEmpty()) {
            return provList.get(0);
        }
        var decisionList = jdbcTemplate.query(
            """
            SELECT vd.decision, vd.recorded_at
            FROM verification_cases vc
            JOIN verification_decisions vd ON vd.verification_case_id = vc.id
            WHERE vc.archive_record_id = ?
            ORDER BY vd.recorded_at DESC LIMIT 1
            """,
            (rs, rowNum) -> new ProvenanceSummary(
                null,
                null,
                null,
                null,
                rs.getString("decision"),
                null,
                rs.getTimestamp("recorded_at") != null ? rs.getTimestamp("recorded_at").toInstant() : null,
                Map.of()
            ),
            archiveRecordId
        );
        return decisionList.isEmpty() ? ProvenanceSummary.empty() : decisionList.get(0);
    }
}
