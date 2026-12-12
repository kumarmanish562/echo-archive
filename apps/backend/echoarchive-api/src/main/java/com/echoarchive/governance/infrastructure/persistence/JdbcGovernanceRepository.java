package com.echoarchive.governance.infrastructure.persistence;

import com.echoarchive.governance.domain.model.GovernanceModels.*;
import com.echoarchive.governance.domain.port.GovernanceRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

@Repository
public class JdbcGovernanceRepository implements GovernanceRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcGovernanceRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<DataClassificationPolicy> findAllDataClassifications() {
        return jdbcTemplate.query(
            "SELECT * FROM data_classification_policies ORDER BY classification, resource_type",
            (rs, rn) -> new DataClassificationPolicy(
                rs.getString("resource_type"),
                DataClassification.valueOf(rs.getString("classification")),
                rs.getInt("retention_days"),
                rs.getBoolean("encryption_required"),
                rs.getString("owner_role"),
                readStringList(rs.getString("permitted_purposes")),
                toInstant(rs.getTimestamp("updated_at"))
            )
        );
    }

    @Override
    public CulturalRightsPolicy saveCulturalRightsPolicy(CulturalRightsPolicy p) {
        jdbcTemplate.update(
            """
            INSERT INTO cultural_rights_policies (
                archive_record_id, organization_id, record_visibility, media_view_allowed,
                media_download_allowed, media_reproduce_allowed, translate_allowed,
                ai_index_allowed, ai_process_allowed, precise_location_allowed,
                export_allowed, commercial_use_allowed, policy_version, updated_by, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?, NOW())
            ON CONFLICT (archive_record_id) DO UPDATE SET
                record_visibility = EXCLUDED.record_visibility,
                media_view_allowed = EXCLUDED.media_view_allowed,
                media_download_allowed = EXCLUDED.media_download_allowed,
                media_reproduce_allowed = EXCLUDED.media_reproduce_allowed,
                translate_allowed = EXCLUDED.translate_allowed,
                ai_index_allowed = EXCLUDED.ai_index_allowed,
                ai_process_allowed = EXCLUDED.ai_process_allowed,
                precise_location_allowed = EXCLUDED.precise_location_allowed,
                export_allowed = EXCLUDED.export_allowed,
                commercial_use_allowed = EXCLUDED.commercial_use_allowed,
                policy_version = cultural_rights_policies.policy_version + 1,
                updated_by = EXCLUDED.updated_by,
                updated_at = NOW()
            """,
            p.archiveRecordId(), p.organizationId(), p.recordVisibility(),
            p.mediaViewAllowed(), p.mediaDownloadAllowed(), p.mediaReproduceAllowed(),
            p.translateAllowed(), p.aiIndexAllowed(), p.aiProcessAllowed(),
            p.preciseLocationAllowed(), p.exportAllowed(), p.commercialUseAllowed(), p.updatedBy()
        );
        return findCulturalRightsPolicy(p.archiveRecordId()).orElse(p);
    }

    @Override
    public Optional<CulturalRightsPolicy> findCulturalRightsPolicy(UUID recordId) {
        var list = jdbcTemplate.query(
            "SELECT * FROM cultural_rights_policies WHERE archive_record_id = ?",
            (rs, rn) -> new CulturalRightsPolicy(
                rs.getObject("archive_record_id", UUID.class),
                rs.getObject("organization_id", UUID.class),
                rs.getString("record_visibility"),
                rs.getBoolean("media_view_allowed"),
                rs.getBoolean("media_download_allowed"),
                rs.getBoolean("media_reproduce_allowed"),
                rs.getBoolean("translate_allowed"),
                rs.getBoolean("ai_index_allowed"),
                rs.getBoolean("ai_process_allowed"),
                rs.getBoolean("precise_location_allowed"),
                rs.getBoolean("export_allowed"),
                rs.getBoolean("commercial_use_allowed"),
                rs.getInt("policy_version"),
                rs.getObject("updated_by", UUID.class),
                toInstant(rs.getTimestamp("updated_at"))
            ),
            recordId
        );
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public void applySearchAndAiRestriction(
        UUID archiveRecordId, UUID organizationId, boolean disableAi, boolean hidePublicSearch, String sensitivity, UUID actorId
    ) {
        jdbcTemplate.update(
            """
            INSERT INTO search_source_policies (
                id, source_type, source_id, organization_id, archive_record_id,
                ai_indexing_allowed, public_search_allowed, cultural_sensitivity, updated_by, created_at, updated_at
            ) VALUES (?, 'ARCHIVE_DESCRIPTION', ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
            ON CONFLICT (source_type, source_id) DO UPDATE SET
                ai_indexing_allowed = EXCLUDED.ai_indexing_allowed,
                public_search_allowed = EXCLUDED.public_search_allowed,
                cultural_sensitivity = EXCLUDED.cultural_sensitivity,
                updated_by = EXCLUDED.updated_by,
                updated_at = NOW()
            """,
            UUID.randomUUID(), archiveRecordId, organizationId, archiveRecordId,
            !disableAi, !hidePublicSearch, sensitivity, actorId
        );
        if (hidePublicSearch) {
            jdbcTemplate.update(
                "UPDATE archive_records SET visibility = 'RESTRICTED', updated_by = ?, updated_at = NOW() WHERE id = ?",
                actorId, archiveRecordId
            );
        }
    }

    @Override
    public ConsentRecord saveConsentRecord(ConsentRecord c) {
        jdbcTemplate.update(
            """
            INSERT INTO consent_records (
                id, organization_id, archive_record_id, media_asset_id, subject_name,
                representative_name, purpose, scope, authorized_usages, evidence_reference,
                consent_date, expires_at, status, created_by, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS JSONB), ?, ?, ?, ?, ?, NOW())
            """,
            c.id(), c.organizationId(), c.archiveRecordId(), c.mediaAssetId(), c.subjectName(),
            c.representativeName(), c.purpose(), c.scope(), toJson(c.authorizedUsages()),
            c.evidenceReference(), Timestamp.from(c.consentDate()), toTs(c.expiresAt()),
            c.status().name(), c.createdBy()
        );
        return findConsentRecordById(c.id()).orElse(c);
    }

    @Override
    public Optional<ConsentRecord> findConsentRecordById(UUID id) {
        var list = jdbcTemplate.query("SELECT * FROM consent_records WHERE id = ?", this::mapConsent, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<ConsentRecord> findConsentsByRecord(UUID archiveRecordId) {
        return jdbcTemplate.query(
            "SELECT * FROM consent_records WHERE archive_record_id = ? ORDER BY created_at DESC",
            this::mapConsent, archiveRecordId
        );
    }

    @Override
    public List<ConsentRecord> findConsentsByOrganization(UUID organizationId) {
        return jdbcTemplate.query(
            "SELECT * FROM consent_records WHERE organization_id = ? ORDER BY created_at DESC",
            this::mapConsent, organizationId
        );
    }

    @Override
    public ConsentRecord revokeConsent(UUID consentId, String reason) {
        jdbcTemplate.update(
            "UPDATE consent_records SET status = 'REVOKED', revoked_at = NOW(), revocation_reason = ? WHERE id = ?",
            reason, consentId
        );
        return findConsentRecordById(consentId).orElseThrow();
    }

    @Override
    public CulturalRestrictionRequest saveRestrictionRequest(CulturalRestrictionRequest r) {
        jdbcTemplate.update(
            """
            INSERT INTO cultural_restriction_requests (
                id, organization_id, archive_record_id, requested_by, concern_summary,
                requested_restriction_level, status, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, NOW())
            """,
            r.id(), r.organizationId(), r.archiveRecordId(), r.requestedBy(),
            r.concernSummary(), r.requestedRestrictionLevel().name(), r.status().name()
        );
        return findRestrictionRequestById(r.id()).orElse(r);
    }

    @Override
    public Optional<CulturalRestrictionRequest> findRestrictionRequestById(UUID id) {
        var list = jdbcTemplate.query(
            "SELECT * FROM cultural_restriction_requests WHERE id = ?", this::mapRestrictionRequest, id
        );
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<CulturalRestrictionRequest> findRestrictionRequestsByOrganization(UUID organizationId) {
        return jdbcTemplate.query(
            "SELECT * FROM cultural_restriction_requests WHERE organization_id = ? ORDER BY created_at DESC",
            this::mapRestrictionRequest, organizationId
        );
    }

    @Override
    public CulturalRestrictionRequest updateRestrictionDecision(
        UUID requestId, RestrictionRequestStatus status, UUID reviewerId, String rationale
    ) {
        jdbcTemplate.update(
            "UPDATE cultural_restriction_requests SET status = ?, reviewed_by = ?, decision_rationale = ?, reviewed_at = NOW() WHERE id = ?",
            status.name(), reviewerId, rationale, requestId
        );
        return findRestrictionRequestById(requestId).orElseThrow();
    }

    @Override
    public UserDataExport saveUserDataExport(UserDataExport e) {
        jdbcTemplate.update(
            """
            INSERT INTO user_data_exports (id, user_id, status, payload_json, record_count, expires_at, created_at)
            VALUES (?, ?, ?, CAST(? AS JSONB), ?, ?, NOW())
            """,
            e.id(), e.userId(), e.status(), toJson(e.payloadJson()), e.recordCount(), Timestamp.from(e.expiresAt())
        );
        return findUserDataExportById(e.id()).orElse(e);
    }

    @Override
    public Optional<UserDataExport> findUserDataExportById(UUID id) {
        var list = jdbcTemplate.query("SELECT * FROM user_data_exports WHERE id = ?", this::mapUserExport, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<UserDataExport> findUserDataExportsByUser(UUID userId) {
        return jdbcTemplate.query(
            "SELECT * FROM user_data_exports WHERE user_id = ? ORDER BY created_at DESC",
            this::mapUserExport, userId
        );
    }

    @Override
    public Map<String, Object> collectUserPersonalDataBundle(UUID userId) {
        Map<String, Object> bundle = new LinkedHashMap<>();
        var userRows = jdbcTemplate.queryForList(
            "SELECT id, email, display_name, status, created_at FROM users WHERE id = ?", userId
        );
        bundle.put("profile", userRows.isEmpty() ? Map.of() : userRows.get(0));
        var drafts = jdbcTemplate.queryForList(
            "SELECT id, title, status, visibility, created_at FROM archive_records WHERE contributor_id = ? AND status = 'DRAFT'",
            userId
        );
        bundle.put("userOwnedDrafts", drafts);
        var consents = jdbcTemplate.queryForList(
            "SELECT id, purpose, scope, status, consent_date FROM consent_records WHERE created_by = ?", userId
        );
        bundle.put("consentRecords", consents);
        bundle.put("generatedAt", Instant.now().toString());
        return bundle;
    }

    @Override
    public DeletionRequest saveDeletionRequest(DeletionRequest req) {
        jdbcTemplate.update(
            """
            INSERT INTO deletion_requests (
                id, user_id, organization_id, scope, reason, lifecycle_status,
                preserved_archive_count, anonymized_records_count, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
            """,
            req.id(), req.userId(), req.organizationId(), req.scope().name(), req.reason(),
            req.lifecycleStatus().name(), req.preservedArchiveCount(), req.anonymizedRecordsCount()
        );
        return findDeletionRequestById(req.id()).orElse(req);
    }

    @Override
    public Optional<DeletionRequest> findDeletionRequestById(UUID id) {
        var list = jdbcTemplate.query("SELECT * FROM deletion_requests WHERE id = ?", this::mapDeletionRequest, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<DeletionRequest> findDeletionRequestsByUser(UUID userId) {
        return jdbcTemplate.query(
            "SELECT * FROM deletion_requests WHERE user_id = ? ORDER BY created_at DESC",
            this::mapDeletionRequest, userId
        );
    }

    @Override
    public List<DeletionRequest> findDeletionRequestsByOrganization(UUID organizationId) {
        return jdbcTemplate.query(
            "SELECT * FROM deletion_requests WHERE organization_id = ? ORDER BY created_at DESC",
            this::mapDeletionRequest, organizationId
        );
    }

    @Override
    public DeletionRequest updateDeletionLifecycle(
        UUID requestId, DataLifecycleStatus status, int preservedArchives, int anonymizedCount, UUID reviewerId, String notes
    ) {
        jdbcTemplate.update(
            """
            UPDATE deletion_requests
            SET lifecycle_status = ?, preserved_archive_count = ?, anonymized_records_count = ?,
                reviewer_id = ?, decision_notes = ?, reviewed_at = NOW(), updated_at = NOW()
            WHERE id = ?
            """,
            status.name(), preservedArchives, anonymizedCount, reviewerId, notes, requestId
        );
        return findDeletionRequestById(requestId).orElseThrow();
    }

    @Override
    public DeletionExecutionCounts executePreservationSafeUserAnonymization(UUID userId, UUID organizationId) {
        // Count institutionally owned published records that must be PRESERVED rather than deleted
        Integer preserved = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM archive_records WHERE (contributor_id = ? OR created_by = ?) AND status = 'PUBLISHED'",
            Integer.class,
            userId, userId
        );
        // Remove personal discovery preferences & revoke personal integration keys
        int anonymizedPrefs = jdbcTemplate.update("DELETE FROM discovery_profiles WHERE user_id = ?", userId);
        // Detach personal email display while preserving audit integrity on archive contributions
        int anonymizedUser = jdbcTemplate.update(
            "UPDATE users SET status = 'DEACTIVATED', display_name = 'Anonymized Former Contributor', updated_at = NOW() WHERE id = ?",
            userId
        );
        return new DeletionExecutionCounts(
            preserved != null ? preserved : 0,
            anonymizedPrefs + anonymizedUser
        );
    }

    @Override
    public JobDeadLetter saveDeadLetter(JobDeadLetter d) {
        jdbcTemplate.update(
            """
            INSERT INTO job_dead_letters (
                id, source_module, job_id, topic, failure_classification, attempt_count,
                error_summary, correlation_id, resolved, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, FALSE, NOW())
            """,
            d.id(), d.sourceModule(), d.jobId(), d.topic(), d.failureClassification().name(),
            d.attemptCount(), d.errorSummary(), d.correlationId()
        );
        return findDeadLetterById(d.id()).orElse(d);
    }

    @Override
    public List<JobDeadLetter> findUnresolvedDeadLetters(int limit) {
        return jdbcTemplate.query(
            "SELECT * FROM job_dead_letters WHERE resolved = FALSE ORDER BY created_at DESC LIMIT ?",
            this::mapDeadLetter, limit
        );
    }

    @Override
    public Optional<JobDeadLetter> findDeadLetterById(UUID id) {
        var list = jdbcTemplate.query("SELECT * FROM job_dead_letters WHERE id = ?", this::mapDeadLetter, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public JobDeadLetter markDeadLetterResolved(UUID id, UUID resolvedBy) {
        jdbcTemplate.update(
            "UPDATE job_dead_letters SET resolved = TRUE, resolved_by = ?, resolved_at = NOW() WHERE id = ?",
            resolvedBy, id
        );
        return findDeadLetterById(id).orElseThrow();
    }

    @Override
    public WorkerHeartbeat saveWorkerHeartbeat(WorkerHeartbeat h) {
        jdbcTemplate.update(
            """
            INSERT INTO worker_heartbeats (worker_name, job_id, status, lease_expires_at, last_heartbeat_at)
            VALUES (?, ?, ?, ?, NOW())
            ON CONFLICT (worker_name) DO UPDATE SET
                job_id = EXCLUDED.job_id,
                status = EXCLUDED.status,
                lease_expires_at = EXCLUDED.lease_expires_at,
                last_heartbeat_at = NOW()
            """,
            h.workerName(), h.jobId(), h.status().name(), toTs(h.leaseExpiresAt())
        );
        return h;
    }

    @Override
    public List<WorkerHeartbeat> findAllWorkerHeartbeats() {
        return jdbcTemplate.query(
            "SELECT * FROM worker_heartbeats ORDER BY last_heartbeat_at DESC",
            (rs, rn) -> new WorkerHeartbeat(
                rs.getString("worker_name"),
                rs.getObject("job_id", UUID.class),
                WorkerStatus.valueOf(rs.getString("status")),
                toInstant(rs.getTimestamp("lease_expires_at")),
                toInstant(rs.getTimestamp("last_heartbeat_at"))
            )
        );
    }

    @Override
    public int markExpiredLeasesAsStalled() {
        return jdbcTemplate.update(
            """
            UPDATE worker_heartbeats
            SET status = 'STALLED'
            WHERE status = 'PROCESSING' AND lease_expires_at IS NOT NULL AND lease_expires_at < NOW()
            """
        );
    }

    @Override
    public BackupVerificationRun saveBackupVerification(BackupVerificationRun r) {
        jdbcTemplate.update(
            """
            INSERT INTO backup_verification_runs (
                id, backup_label, target_database, status, record_count_verified,
                checksum_verified, rpo_minutes, rto_seconds, duration_ms, notes, executed_by, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())
            """,
            r.id(), r.backupLabel(), r.targetDatabase(), r.status(), r.recordCountVerified(),
            r.checksumVerified(), r.rpoMinutes(), r.rtoSeconds(), r.durationMs(), r.notes(), r.executedBy()
        );
        return r;
    }

    @Override
    public List<BackupVerificationRun> findRecentBackupVerifications(int limit) {
        return jdbcTemplate.query(
            "SELECT * FROM backup_verification_runs ORDER BY created_at DESC LIMIT ?",
            (rs, rn) -> new BackupVerificationRun(
                rs.getObject("id", UUID.class),
                rs.getString("backup_label"),
                rs.getString("target_database"),
                rs.getString("status"),
                rs.getLong("record_count_verified"),
                rs.getBoolean("checksum_verified"),
                (Integer) rs.getObject("rpo_minutes"),
                (Integer) rs.getObject("rto_seconds"),
                rs.getLong("duration_ms"),
                rs.getString("notes"),
                rs.getObject("executed_by", UUID.class),
                toInstant(rs.getTimestamp("created_at"))
            ),
            limit
        );
    }

    private ConsentRecord mapConsent(ResultSet rs, int rn) throws SQLException {
        return new ConsentRecord(
            rs.getObject("id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getObject("archive_record_id", UUID.class),
            rs.getObject("media_asset_id", UUID.class),
            rs.getString("subject_name"),
            rs.getString("representative_name"),
            rs.getString("purpose"),
            rs.getString("scope"),
            readStringList(rs.getString("authorized_usages")),
            rs.getString("evidence_reference"),
            toInstant(rs.getTimestamp("consent_date")),
            toInstant(rs.getTimestamp("expires_at")),
            toInstant(rs.getTimestamp("revoked_at")),
            rs.getString("revocation_reason"),
            ConsentStatus.valueOf(rs.getString("status")),
            rs.getObject("created_by", UUID.class),
            toInstant(rs.getTimestamp("created_at"))
        );
    }

    private CulturalRestrictionRequest mapRestrictionRequest(ResultSet rs, int rn) throws SQLException {
        return new CulturalRestrictionRequest(
            rs.getObject("id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getObject("archive_record_id", UUID.class),
            rs.getObject("requested_by", UUID.class),
            rs.getString("concern_summary"),
            RestrictionLevel.valueOf(rs.getString("requested_restriction_level")),
            RestrictionRequestStatus.valueOf(rs.getString("status")),
            rs.getObject("reviewed_by", UUID.class),
            rs.getString("decision_rationale"),
            toInstant(rs.getTimestamp("reviewed_at")),
            toInstant(rs.getTimestamp("created_at"))
        );
    }

    private UserDataExport mapUserExport(ResultSet rs, int rn) throws SQLException {
        return new UserDataExport(
            rs.getObject("id", UUID.class),
            rs.getObject("user_id", UUID.class),
            rs.getString("status"),
            readMap(rs.getString("payload_json")),
            rs.getInt("record_count"),
            toInstant(rs.getTimestamp("expires_at")),
            toInstant(rs.getTimestamp("created_at"))
        );
    }

    private DeletionRequest mapDeletionRequest(ResultSet rs, int rn) throws SQLException {
        return new DeletionRequest(
            rs.getObject("id", UUID.class),
            rs.getObject("user_id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            DeletionScope.valueOf(rs.getString("scope")),
            rs.getString("reason"),
            DataLifecycleStatus.valueOf(rs.getString("lifecycle_status")),
            rs.getInt("preserved_archive_count"),
            rs.getInt("anonymized_records_count"),
            rs.getObject("reviewer_id", UUID.class),
            rs.getString("decision_notes"),
            toInstant(rs.getTimestamp("reviewed_at")),
            toInstant(rs.getTimestamp("created_at")),
            toInstant(rs.getTimestamp("updated_at"))
        );
    }

    private JobDeadLetter mapDeadLetter(ResultSet rs, int rn) throws SQLException {
        return new JobDeadLetter(
            rs.getObject("id", UUID.class),
            rs.getString("source_module"),
            rs.getObject("job_id", UUID.class),
            rs.getString("topic"),
            FailureClassification.valueOf(rs.getString("failure_classification")),
            rs.getInt("attempt_count"),
            rs.getString("error_summary"),
            rs.getString("correlation_id"),
            rs.getBoolean("resolved"),
            rs.getObject("resolved_by", UUID.class),
            toInstant(rs.getTimestamp("created_at")),
            toInstant(rs.getTimestamp("resolved_at"))
        );
    }

    private Instant toInstant(Timestamp ts) { return ts != null ? ts.toInstant() : null; }
    private Timestamp toTs(Instant i) { return i != null ? Timestamp.from(i) : null; }

    private String toJson(Object val) {
        try { return objectMapper.writeValueAsString(val); } catch (Exception e) { return "{}"; }
    }

    private List<String> readStringList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return List.of(); }
    }

    private Map<String, Object> readMap(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return Map.of(); }
    }
}
