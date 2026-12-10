package com.echoarchive.interoperability.infrastructure.persistence;

import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.*;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;
import com.echoarchive.interoperability.domain.port.InteroperabilityRepository;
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
public class JdbcInteroperabilityRepository implements InteroperabilityRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcInteroperabilityRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public Institution saveInstitution(Institution inst) {
        jdbcTemplate.update(
            """
            INSERT INTO institutions (
                id, organization_id, name, institution_type, description, website,
                country, location_summary, contact_email, external_identifier,
                public_visible, created_by, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
            ON CONFLICT (organization_id, name) DO UPDATE SET
                institution_type = EXCLUDED.institution_type,
                description = EXCLUDED.description,
                website = EXCLUDED.website,
                country = EXCLUDED.country,
                location_summary = EXCLUDED.location_summary,
                contact_email = EXCLUDED.contact_email,
                external_identifier = EXCLUDED.external_identifier,
                public_visible = EXCLUDED.public_visible,
                updated_at = NOW()
            """,
            inst.id(), inst.organizationId(), inst.name(), inst.institutionType().name(),
            inst.description(), inst.website(), inst.country(), inst.locationSummary(),
            inst.contactEmail(), inst.externalIdentifier(), inst.publicVisible(), inst.createdBy()
        );
        return findInstitutionById(inst.id()).orElse(inst);
    }

    @Override
    public Optional<Institution> findInstitutionById(UUID id) {
        var list = jdbcTemplate.query(
            "SELECT * FROM institutions WHERE id = ?",
            this::mapInstitution,
            id
        );
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<Institution> findInstitutionsForUser(UUID userId, boolean platformAdmin) {
        if (platformAdmin) {
            return jdbcTemplate.query("SELECT * FROM institutions ORDER BY created_at DESC", this::mapInstitution);
        }
        return jdbcTemplate.query(
            """
            SELECT i.* FROM institutions i
            WHERE i.public_visible = TRUE
               OR (CAST(? AS UUID) IS NOT NULL AND EXISTS (
                    SELECT 1 FROM organization_memberships om
                    WHERE om.organization_id = i.organization_id
                      AND om.user_id = CAST(? AS UUID)
                      AND om.status = 'ACTIVE'
               ))
            ORDER BY i.created_at DESC
            """,
            this::mapInstitution,
            userId, userId
        );
    }

    @Override
    public InstitutionMember saveInstitutionMember(InstitutionMember member) {
        jdbcTemplate.update(
            """
            INSERT INTO institution_memberships (id, institution_id, user_id, role_code, active, created_at)
            VALUES (?, ?, ?, ?, ?, NOW())
            ON CONFLICT (institution_id, user_id) DO UPDATE SET
                role_code = EXCLUDED.role_code,
                active = EXCLUDED.active
            """,
            member.id(), member.institutionId(), member.userId(), member.roleCode(), member.active()
        );
        return member;
    }

    @Override
    public List<InstitutionMember> findInstitutionMembers(UUID institutionId) {
        return jdbcTemplate.query(
            "SELECT * FROM institution_memberships WHERE institution_id = ? ORDER BY created_at ASC",
            (rs, rn) -> new InstitutionMember(
                rs.getObject("id", UUID.class),
                rs.getObject("institution_id", UUID.class),
                rs.getObject("user_id", UUID.class),
                rs.getString("role_code"),
                rs.getBoolean("active"),
                toInstant(rs.getTimestamp("created_at"))
            ),
            institutionId
        );
    }

    @Override
    public IntegrationConnection saveConnection(IntegrationConnection conn) {
        jdbcTemplate.update(
            """
            INSERT INTO integration_connections (
                id, institution_id, organization_id, connection_name, protocol, base_url,
                authentication_type, credential_reference, metadata_format, default_language,
                enabled, allow_local_mock, sync_frequency, health_status, created_by, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
            ON CONFLICT (id) DO UPDATE SET
                connection_name = EXCLUDED.connection_name,
                base_url = EXCLUDED.base_url,
                authentication_type = EXCLUDED.authentication_type,
                credential_reference = EXCLUDED.credential_reference,
                metadata_format = EXCLUDED.metadata_format,
                default_language = EXCLUDED.default_language,
                enabled = EXCLUDED.enabled,
                allow_local_mock = EXCLUDED.allow_local_mock,
                sync_frequency = EXCLUDED.sync_frequency,
                updated_at = NOW()
            """,
            conn.id(), conn.institutionId(), conn.organizationId(), conn.connectionName(),
            conn.protocol().name(), conn.baseUrl(), conn.authenticationType().name(),
            conn.credentialReference(), conn.metadataFormat(), conn.defaultLanguage(),
            conn.enabled(), conn.allowLocalMock(), conn.syncFrequency().name(),
            conn.healthStatus().name(), conn.createdBy()
        );
        return findConnectionById(conn.id()).orElse(conn);
    }

    @Override
    public Optional<IntegrationConnection> findConnectionById(UUID id) {
        var list = jdbcTemplate.query(
            """
            SELECT c.*, EXISTS(SELECT 1 FROM integration_credentials ic WHERE ic.connection_id = c.id AND ic.active = TRUE) AS has_cred
            FROM integration_connections c
            WHERE c.id = ?
            """,
            this::mapConnection,
            id
        );
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<IntegrationConnection> findConnectionsForOrganization(UUID organizationId) {
        return jdbcTemplate.query(
            """
            SELECT c.*, EXISTS(SELECT 1 FROM integration_credentials ic WHERE ic.connection_id = c.id AND ic.active = TRUE) AS has_cred
            FROM integration_connections c
            WHERE c.organization_id = ?
            ORDER BY c.created_at DESC
            """,
            this::mapConnection,
            organizationId
        );
    }

    @Override
    public List<IntegrationConnection> findAllConnectionsForUser(UUID userId, boolean platformAdmin) {
        if (platformAdmin) {
            return jdbcTemplate.query(
                """
                SELECT c.*, EXISTS(SELECT 1 FROM integration_credentials ic WHERE ic.connection_id = c.id AND ic.active = TRUE) AS has_cred
                FROM integration_connections c ORDER BY c.created_at DESC
                """,
                this::mapConnection
            );
        }
        return jdbcTemplate.query(
            """
            SELECT c.*, EXISTS(SELECT 1 FROM integration_credentials ic WHERE ic.connection_id = c.id AND ic.active = TRUE) AS has_cred
            FROM integration_connections c
            JOIN organization_memberships om ON om.organization_id = c.organization_id
            WHERE om.user_id = ? AND om.status = 'ACTIVE'
            ORDER BY c.created_at DESC
            """,
            this::mapConnection,
            userId
        );
    }

    @Override
    public void updateConnectionHealth(UUID connectionId, ConnectionHealthStatus status, String failureMessage, Instant lastSyncAt) {
        jdbcTemplate.update(
            """
            UPDATE integration_connections
            SET health_status = ?, last_failure_message = ?,
                last_successful_sync_at = COALESCE(?, last_successful_sync_at),
                updated_at = NOW()
            WHERE id = ?
            """,
            status.name(), failureMessage, lastSyncAt != null ? Timestamp.from(lastSyncAt) : null, connectionId
        );
    }

    @Override
    public void deleteOrDisableConnection(UUID connectionId) {
        jdbcTemplate.update(
            "UPDATE integration_connections SET enabled = FALSE, health_status = 'DISABLED', updated_at = NOW() WHERE id = ?",
            connectionId
        );
    }

    @Override
    public void saveEncryptedCredential(EncryptedCredential credential) {
        jdbcTemplate.update("UPDATE integration_credentials SET active = FALSE WHERE connection_id = ?", credential.connectionId());
        jdbcTemplate.update(
            """
            INSERT INTO integration_credentials (
                id, connection_id, key_version, credential_type, encrypted_secret,
                iv_base64, active, rotated_at, created_by, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, TRUE, ?, ?, NOW())
            """,
            credential.id(), credential.connectionId(), credential.keyVersion(),
            credential.credentialType().name(), credential.encryptedSecret(),
            credential.ivBase64(), credential.rotatedAt() != null ? Timestamp.from(credential.rotatedAt()) : null,
            credential.createdBy()
        );
    }

    @Override
    public Optional<EncryptedCredential> findActiveCredentialForConnection(UUID connectionId) {
        var list = jdbcTemplate.query(
            "SELECT * FROM integration_credentials WHERE connection_id = ? AND active = TRUE ORDER BY created_at DESC LIMIT 1",
            (rs, rn) -> new EncryptedCredential(
                rs.getObject("id", UUID.class),
                rs.getObject("connection_id", UUID.class),
                rs.getInt("key_version"),
                AuthenticationType.valueOf(rs.getString("credential_type")),
                rs.getString("encrypted_secret"),
                rs.getString("iv_base64"),
                rs.getBoolean("active"),
                toInstant(rs.getTimestamp("rotated_at")),
                rs.getObject("created_by", UUID.class),
                toInstant(rs.getTimestamp("created_at"))
            ),
            connectionId
        );
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public MetadataMappingProfile saveMappingProfile(MetadataMappingProfile profile) {
        jdbcTemplate.update(
            """
            INSERT INTO metadata_mapping_profiles (
                id, organization_id, institution_id, profile_name, source_format,
                version_number, active, created_by, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
            """,
            profile.id(), profile.organizationId(), profile.institutionId(), profile.profileName(),
            profile.sourceFormat(), profile.versionNumber(), profile.active(), profile.createdBy()
        );
        for (MappingRule r : profile.rules()) {
            jdbcTemplate.update(
                """
                INSERT INTO metadata_mapping_rules (
                    id, profile_id, source_field, target_field, transform_type, required, default_value, sort_order
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                r.id(), profile.id(), r.sourceField(), r.targetField(),
                r.transformType(), r.required(), r.defaultValue(), r.sortOrder()
            );
        }
        return findMappingProfileById(profile.id()).orElse(profile);
    }

    @Override
    public Optional<MetadataMappingProfile> findMappingProfileById(UUID id) {
        var list = jdbcTemplate.query("SELECT * FROM metadata_mapping_profiles WHERE id = ?", this::mapMappingProfile, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<MetadataMappingProfile> findMappingProfilesByOrganization(UUID organizationId) {
        return jdbcTemplate.query(
            "SELECT * FROM metadata_mapping_profiles WHERE organization_id = ? ORDER BY created_at DESC",
            this::mapMappingProfile,
            organizationId
        );
    }

    @Override
    public HarvestJob saveHarvestJob(HarvestJob job) {
        jdbcTemplate.update(
            """
            INSERT INTO harvest_jobs (
                id, connection_id, organization_id, set_spec, metadata_prefix, from_date, until_date,
                status, discovered_count, processed_count, failed_count, retry_count,
                resumption_token, last_error, started_at, completed_at, created_by, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
            ON CONFLICT (id) DO UPDATE SET
                status = EXCLUDED.status,
                discovered_count = EXCLUDED.discovered_count,
                processed_count = EXCLUDED.processed_count,
                failed_count = EXCLUDED.failed_count,
                retry_count = EXCLUDED.retry_count,
                resumption_token = EXCLUDED.resumption_token,
                last_error = EXCLUDED.last_error,
                completed_at = EXCLUDED.completed_at,
                updated_at = NOW()
            """,
            job.id(), job.connectionId(), job.organizationId(), job.setSpec(), job.metadataPrefix(),
            job.fromDate(), job.untilDate(), job.status().name(), job.discoveredCount(),
            job.processedCount(), job.failedCount(), job.retryCount(), job.resumptionToken(),
            job.lastError(), toTs(job.startedAt()), toTs(job.completedAt()), job.createdBy()
        );
        return findHarvestJobById(job.id()).orElse(job);
    }

    @Override
    public Optional<HarvestJob> findHarvestJobById(UUID id) {
        var list = jdbcTemplate.query("SELECT * FROM harvest_jobs WHERE id = ?", this::mapHarvestJob, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<HarvestJob> findHarvestJobsByConnection(UUID connectionId, int limit) {
        return jdbcTemplate.query(
            "SELECT * FROM harvest_jobs WHERE connection_id = ? ORDER BY created_at DESC LIMIT ?",
            this::mapHarvestJob,
            connectionId, limit
        );
    }

    @Override
    public void saveHarvestCheckpoint(HarvestCheckpoint cp) {
        jdbcTemplate.update(
            """
            INSERT INTO harvest_checkpoints (connection_id, metadata_prefix, last_resumption_token, last_datestamp, updated_at)
            VALUES (?, ?, ?, ?, NOW())
            ON CONFLICT (connection_id) DO UPDATE SET
                metadata_prefix = EXCLUDED.metadata_prefix,
                last_resumption_token = EXCLUDED.last_resumption_token,
                last_datestamp = EXCLUDED.last_datestamp,
                updated_at = NOW()
            """,
            cp.connectionId(), cp.metadataPrefix(), cp.lastResumptionToken(), cp.lastDatestamp()
        );
    }

    @Override
    public Optional<HarvestCheckpoint> findHarvestCheckpoint(UUID connectionId) {
        var list = jdbcTemplate.query(
            "SELECT * FROM harvest_checkpoints WHERE connection_id = ?",
            (rs, rn) -> new HarvestCheckpoint(
                rs.getObject("connection_id", UUID.class),
                rs.getString("metadata_prefix"),
                rs.getString("last_resumption_token"),
                rs.getString("last_datestamp"),
                toInstant(rs.getTimestamp("updated_at"))
            ),
            connectionId
        );
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public ExternalMetadataRecord saveExternalRecord(ExternalMetadataRecord rec) {
        jdbcTemplate.update(
            """
            INSERT INTO external_metadata_records (
                id, connection_id, organization_id, external_identifier, metadata_format,
                original_metadata, normalized_metadata, unknown_fields, validation_warnings,
                metadata_hash, record_status, duplicate_archive_record_id, rights_statement,
                attribution, source_url, source_updated_at, harvested_at, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, CAST(? AS JSONB), CAST(? AS JSONB), CAST(? AS JSONB), ?, ?, ?, ?, ?, ?, ?, NOW(), NOW(), NOW())
            ON CONFLICT (connection_id, external_identifier) DO UPDATE SET
                original_metadata = EXCLUDED.original_metadata,
                normalized_metadata = EXCLUDED.normalized_metadata,
                unknown_fields = EXCLUDED.unknown_fields,
                validation_warnings = EXCLUDED.validation_warnings,
                metadata_hash = EXCLUDED.metadata_hash,
                record_status = EXCLUDED.record_status,
                duplicate_archive_record_id = EXCLUDED.duplicate_archive_record_id,
                rights_statement = EXCLUDED.rights_statement,
                attribution = EXCLUDED.attribution,
                source_url = EXCLUDED.source_url,
                source_updated_at = EXCLUDED.source_updated_at,
                harvested_at = NOW(),
                updated_at = NOW()
            """,
            rec.id(), rec.connectionId(), rec.organizationId(), rec.externalIdentifier(), rec.metadataFormat(),
            rec.originalMetadata(), toJson(rec.normalizedMetadata()), toJson(rec.unknownFields()),
            toJson(rec.validationWarnings()), rec.metadataHash(), rec.recordStatus().name(),
            rec.duplicateArchiveRecordId(), rec.rightsStatement(), rec.attribution(),
            rec.sourceUrl(), rec.sourceUpdatedAt()
        );
        return findExternalRecordByConnectionAndIdentifier(rec.connectionId(), rec.externalIdentifier()).orElse(rec);
    }

    @Override
    public Optional<ExternalMetadataRecord> findExternalRecordById(UUID id) {
        var list = jdbcTemplate.query("SELECT * FROM external_metadata_records WHERE id = ?", this::mapExternalRecord, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public Optional<ExternalMetadataRecord> findExternalRecordByConnectionAndIdentifier(UUID connectionId, String externalId) {
        var list = jdbcTemplate.query(
            "SELECT * FROM external_metadata_records WHERE connection_id = ? AND external_identifier = ?",
            this::mapExternalRecord,
            connectionId, externalId
        );
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<ExternalMetadataRecord> findExternalRecordsByConnection(UUID connectionId, int limit) {
        return jdbcTemplate.query(
            "SELECT * FROM external_metadata_records WHERE connection_id = ? ORDER BY harvested_at DESC LIMIT ?",
            this::mapExternalRecord,
            connectionId, limit
        );
    }

    @Override
    public Optional<UUID> findDuplicateArchiveRecordId(UUID organizationId, String externalIdentifier, String title) {
        var byRef = jdbcTemplate.queryForList(
            "SELECT archive_record_id FROM external_references WHERE organization_id = ? AND external_identifier = ? AND archive_record_id IS NOT NULL LIMIT 1",
            UUID.class,
            organizationId, externalIdentifier
        );
        if (!byRef.isEmpty()) return Optional.of(byRef.get(0));

        if (title != null && !title.isBlank()) {
            var byTitle = jdbcTemplate.queryForList(
                "SELECT id FROM archive_records WHERE organization_id = ? AND LOWER(title) = LOWER(?) AND status <> 'REJECTED' LIMIT 1",
                UUID.class,
                organizationId, title.trim()
            );
            if (!byTitle.isEmpty()) return Optional.of(byTitle.get(0));
        }
        return Optional.empty();
    }

    @Override
    public ImportJob saveImportJob(ImportJob job) {
        jdbcTemplate.update(
            """
            INSERT INTO import_jobs (
                id, external_metadata_record_id, organization_id, collection_id, mapping_profile_id,
                status, duplicate_detected, proposed_payload, review_notes, reviewed_by, reviewed_at,
                imported_archive_record_id, created_by, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, CAST(? AS JSONB), ?, ?, ?, ?, ?, NOW(), NOW())
            ON CONFLICT (id) DO UPDATE SET
                status = EXCLUDED.status,
                review_notes = EXCLUDED.review_notes,
                reviewed_by = EXCLUDED.reviewed_by,
                reviewed_at = EXCLUDED.reviewed_at,
                imported_archive_record_id = EXCLUDED.imported_archive_record_id,
                updated_at = NOW()
            """,
            job.id(), job.externalMetadataRecordId(), job.organizationId(), job.collectionId(),
            job.mappingProfileId(), job.status().name(), job.duplicateDetected(), toJson(job.proposedPayload()),
            job.reviewNotes(), job.reviewedBy(), toTs(job.reviewedAt()),
            job.importedArchiveRecordId(), job.createdBy()
        );
        return findImportJobById(job.id()).orElse(job);
    }

    @Override
    public Optional<ImportJob> findImportJobById(UUID id) {
        var list = jdbcTemplate.query("SELECT * FROM import_jobs WHERE id = ?", this::mapImportJob, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<ImportJob> findImportJobsByOrganization(UUID organizationId, int limit) {
        return jdbcTemplate.query(
            "SELECT * FROM import_jobs WHERE organization_id = ? ORDER BY created_at DESC LIMIT ?",
            this::mapImportJob,
            organizationId, limit
        );
    }

    @Override
    public ImportedRecordMapping saveImportedMapping(ImportedRecordMapping mapping) {
        jdbcTemplate.update(
            """
            INSERT INTO imported_record_mappings (
                id, connection_id, external_metadata_record_id, archive_record_id, organization_id,
                mapping_status, mapping_version, externally_managed_fields, imported_at, last_synchronized_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, CAST(? AS JSONB), NOW(), ?, NOW())
            ON CONFLICT (external_metadata_record_id) DO UPDATE SET
                mapping_status = EXCLUDED.mapping_status,
                last_synchronized_at = EXCLUDED.last_synchronized_at,
                updated_at = NOW()
            """,
            mapping.id(), mapping.connectionId(), mapping.externalMetadataRecordId(),
            mapping.archiveRecordId(), mapping.organizationId(), mapping.mappingStatus(),
            mapping.mappingVersion(), toJson(mapping.externallyManagedFields()),
            toTs(mapping.lastSynchronizedAt())
        );
        return findImportedMappingByExternalRecordId(mapping.externalMetadataRecordId()).orElse(mapping);
    }

    @Override
    public Optional<ImportedRecordMapping> findImportedMappingByExternalRecordId(UUID externalRecordId) {
        var list = jdbcTemplate.query(
            "SELECT * FROM imported_record_mappings WHERE external_metadata_record_id = ?",
            this::mapImportedMapping,
            externalRecordId
        );
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<ImportedRecordMapping> findImportedMappingsByConnection(UUID connectionId) {
        return jdbcTemplate.query(
            "SELECT * FROM imported_record_mappings WHERE connection_id = ? ORDER BY imported_at DESC",
            this::mapImportedMapping,
            connectionId
        );
    }

    @Override
    public ExternalReference saveExternalReference(ExternalReference ref) {
        jdbcTemplate.update(
            """
            INSERT INTO external_references (
                id, organization_id, archive_record_id, source_institution, external_identifier,
                source_url, reference_type, attribution, rights_statement, access_status, created_by, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())
            """,
            ref.id(), ref.organizationId(), ref.archiveRecordId(), ref.sourceInstitution(),
            ref.externalIdentifier(), ref.sourceUrl(), ref.referenceType().name(),
            ref.attribution(), ref.rightsStatement(), ref.accessStatus().name(), ref.createdBy()
        );
        return ref;
    }

    @Override
    public List<ExternalReference> findExternalReferencesByOrganization(UUID organizationId) {
        return jdbcTemplate.query(
            "SELECT * FROM external_references WHERE organization_id = ? ORDER BY created_at DESC",
            this::mapExternalRef,
            organizationId
        );
    }

    @Override
    public Optional<ExternalReference> findExternalReferenceById(UUID id) {
        var list = jdbcTemplate.query("SELECT * FROM external_references WHERE id = ?", this::mapExternalRef, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public void deleteExternalReference(UUID id) {
        jdbcTemplate.update("DELETE FROM external_references WHERE id = ?", id);
    }

    @Override
    public IiifManifestRecord saveIiifManifest(IiifManifestRecord m) {
        jdbcTemplate.update(
            """
            INSERT INTO iiif_manifests (
                id, connection_id, organization_id, manifest_url, iiif_version, label, attribution,
                license_url, description, canvas_count, manifest_metadata, canvases, validated_at, created_by
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS JSONB), CAST(? AS JSONB), NOW(), ?)
            """,
            m.id(), m.connectionId(), m.organizationId(), m.manifestUrl(), m.iiifVersion(),
            m.label(), m.attribution(), m.licenseUrl(), m.description(), m.canvasCount(),
            toJson(m.metadataEntries()), toJson(m.canvases()), m.createdBy()
        );
        return findIiifManifestById(m.id()).orElse(m);
    }

    @Override
    public Optional<IiifManifestRecord> findIiifManifestById(UUID id) {
        var list = jdbcTemplate.query("SELECT * FROM iiif_manifests WHERE id = ?", this::mapIiifManifest, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<IiifManifestRecord> findIiifManifestsByOrganization(UUID organizationId, int limit) {
        return jdbcTemplate.query(
            "SELECT * FROM iiif_manifests WHERE organization_id = ? ORDER BY validated_at DESC LIMIT ?",
            this::mapIiifManifest,
            organizationId, limit
        );
    }

    @Override
    public SynchronizationJob saveSynchronizationJob(SynchronizationJob job) {
        jdbcTemplate.update(
            """
            INSERT INTO synchronization_jobs (
                id, connection_id, organization_id, sync_mode, status, changes_detected,
                conflicts_detected, applied_count, last_error, started_at, completed_at, created_by, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())
            """,
            job.id(), job.connectionId(), job.organizationId(), job.syncMode().name(),
            job.status().name(), job.changesDetected(), job.conflictsDetected(),
            job.appliedCount(), job.lastError(), toTs(job.startedAt()),
            toTs(job.completedAt()), job.createdBy()
        );
        if (job.changes() != null) {
            for (SyncChange c : job.changes()) {
                jdbcTemplate.update(
                    """
                    INSERT INTO synchronization_changes (
                        id, sync_job_id, imported_mapping_id, field_name, previous_value,
                        external_value, internal_protected, resolution_status, created_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW())
                    """,
                    c.id(), job.id(), c.importedMappingId(), c.fieldName(),
                    c.previousValue(), c.externalValue(), c.internalProtected(), c.resolutionStatus().name()
                );
            }
        }
        return job;
    }

    @Override
    public List<SynchronizationJob> findSynchronizationJobsByConnection(UUID connectionId, int limit) {
        return jdbcTemplate.query(
            "SELECT * FROM synchronization_jobs WHERE connection_id = ? ORDER BY created_at DESC LIMIT ?",
            (rs, rn) -> {
                UUID jId = rs.getObject("id", UUID.class);
                return new SynchronizationJob(
                    jId,
                    rs.getObject("connection_id", UUID.class),
                    rs.getObject("organization_id", UUID.class),
                    SyncMode.valueOf(rs.getString("sync_mode")),
                    SyncJobStatus.valueOf(rs.getString("status")),
                    rs.getInt("changes_detected"),
                    rs.getInt("conflicts_detected"),
                    rs.getInt("applied_count"),
                    rs.getString("last_error"),
                    findSyncChangesForJob(jId),
                    toInstant(rs.getTimestamp("started_at")),
                    toInstant(rs.getTimestamp("completed_at")),
                    rs.getObject("created_by", UUID.class)
                );
            },
            connectionId, limit
        );
    }

    @Override
    public Optional<SyncChange> findSyncChangeById(UUID changeId) {
        var list = jdbcTemplate.query("SELECT * FROM synchronization_changes WHERE id = ?", this::mapSyncChange, changeId);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public SyncChange updateSyncChangeResolution(UUID changeId, SyncResolutionStatus status, UUID resolvedBy) {
        jdbcTemplate.update(
            "UPDATE synchronization_changes SET resolution_status = ?, resolved_by = ?, resolved_at = NOW() WHERE id = ?",
            status.name(), resolvedBy, changeId
        );
        return findSyncChangeById(changeId).orElseThrow();
    }

    @Override
    public ExportJob saveExportJob(ExportJob job) {
        jdbcTemplate.update(
            """
            INSERT INTO export_jobs (
                id, organization_id, requested_by, collection_id, format, filter_criteria,
                status, record_count, content_payload, storage_key, expires_at, created_at
            ) VALUES (?, ?, ?, ?, ?, CAST(? AS JSONB), ?, ?, ?, ?, ?, NOW())
            """,
            job.id(), job.organizationId(), job.requestedBy(), job.collectionId(),
            job.format().name(), toJson(job.filterCriteria()), job.status().name(),
            job.recordCount(), job.contentPayload(), job.storageKey(), toTs(job.expiresAt())
        );
        return findExportJobById(job.id()).orElse(job);
    }

    @Override
    public Optional<ExportJob> findExportJobById(UUID id) {
        var list = jdbcTemplate.query("SELECT * FROM export_jobs WHERE id = ?", this::mapExportJob, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    @Override
    public List<ExportJob> findExportJobsByOrganization(UUID organizationId, int limit) {
        return jdbcTemplate.query(
            "SELECT * FROM export_jobs WHERE organization_id = ? ORDER BY created_at DESC LIMIT ?",
            this::mapExportJob,
            organizationId, limit
        );
    }

    @Override
    public void markExportDownloaded(UUID exportId) {
        jdbcTemplate.update("UPDATE export_jobs SET downloaded_at = NOW() WHERE id = ?", exportId);
    }

    @Override
    public IntegrationApiKey saveApiKey(UUID id, UUID organizationId, String keyName, String keyPrefix, String keyHash, List<String> scopes, Instant expiresAt, UUID createdBy) {
        jdbcTemplate.update(
            """
            INSERT INTO integration_api_keys (id, organization_id, key_name, key_prefix, key_hash, scopes, active, expires_at, created_by, created_at)
            VALUES (?, ?, ?, ?, ?, CAST(? AS JSONB), TRUE, ?, ?, NOW())
            """,
            id, organizationId, keyName, keyPrefix, keyHash, toJson(scopes), toTs(expiresAt), createdBy
        );
        return new IntegrationApiKey(id, organizationId, keyName, keyPrefix, scopes, true, expiresAt, null, createdBy, Instant.now());
    }

    @Override
    public List<IntegrationApiKey> findApiKeysByOrganization(UUID organizationId) {
        return jdbcTemplate.query(
            "SELECT id, organization_id, key_name, key_prefix, scopes, active, expires_at, last_used_at, created_by, created_at FROM integration_api_keys WHERE organization_id = ? ORDER BY created_at DESC",
            (rs, rn) -> new IntegrationApiKey(
                rs.getObject("id", UUID.class),
                rs.getObject("organization_id", UUID.class),
                rs.getString("key_name"),
                rs.getString("key_prefix"),
                readStringList(rs.getString("scopes")),
                rs.getBoolean("active"),
                toInstant(rs.getTimestamp("expires_at")),
                toInstant(rs.getTimestamp("last_used_at")),
                rs.getObject("created_by", UUID.class),
                toInstant(rs.getTimestamp("created_at"))
            ),
            organizationId
        );
    }

    @Override
    public void revokeApiKey(UUID apiKeyId) {
        jdbcTemplate.update("UPDATE integration_api_keys SET active = FALSE WHERE id = ?", apiKeyId);
    }

    @Override
    public void appendAuditLog(UUID organizationId, UUID actorUserId, String action, String targetType, UUID targetId, Map<String, Object> metadata) {
        jdbcTemplate.update(
            """
            INSERT INTO integration_audit_logs (id, organization_id, actor_user_id, action, target_type, target_id, metadata, created_at)
            VALUES (?, ?, ?, ?, ?, ?, CAST(? AS JSONB), NOW())
            """,
            UUID.randomUUID(), organizationId, actorUserId, action, targetType, targetId, toJson(metadata != null ? metadata : Map.of())
        );
    }

    @Override
    public List<IntegrationAuditEntry> findAuditLogsByOrganization(UUID organizationId, int limit) {
        return jdbcTemplate.query(
            "SELECT * FROM integration_audit_logs WHERE organization_id = ? ORDER BY created_at DESC LIMIT ?",
            (rs, rn) -> new IntegrationAuditEntry(
                rs.getObject("id", UUID.class),
                rs.getObject("organization_id", UUID.class),
                rs.getObject("actor_user_id", UUID.class),
                rs.getString("action"),
                rs.getString("target_type"),
                rs.getObject("target_id", UUID.class),
                readMap(rs.getString("metadata")),
                toInstant(rs.getTimestamp("created_at"))
            ),
            organizationId, limit
        );
    }

    @Override
    public List<Map<String, Object>> findExportableArchiveRecords(UUID organizationId, UUID collectionId, boolean publicOnly, int limit) {
        StringBuilder sql = new StringBuilder(
            """
            SELECT ar.id, ar.title, ar.description, ar.creator, ar.region, ar.visibility, ar.status,
                   l.code AS language_code, ac.name AS category_name,
                   COALESCE((SELECT BOOL_AND(ssp.ai_indexing_allowed) FROM search_source_policies ssp WHERE ssp.archive_record_id = ar.id), TRUE) AS ai_indexing_allowed
            FROM archive_records ar
            LEFT JOIN languages l ON l.id = ar.primary_language_id
            LEFT JOIN archive_categories ac ON ac.id = ar.category_id
            WHERE ar.organization_id = ?
              AND ar.status NOT IN ('REJECTED', 'ARCHIVED')
              AND ar.visibility <> 'RESTRICTED'
            """
        );
        List<Object> params = new ArrayList<>();
        params.add(organizationId);
        if (publicOnly) {
            sql.append(" AND ar.visibility = 'PUBLIC' AND ar.status = 'PUBLISHED' ");
        }
        if (collectionId != null) {
            sql.append(" AND ar.collection_id = ? ");
            params.add(collectionId);
        }
        sql.append(" ORDER BY ar.updated_at DESC LIMIT ? ");
        params.add(limit);

        return jdbcTemplate.query(
            sql.toString(),
            (rs, rn) -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", rs.getObject("id", UUID.class));
                m.put("title", rs.getString("title"));
                m.put("description", rs.getString("description"));
                m.put("creator", rs.getString("creator"));
                m.put("region", rs.getString("region"));
                m.put("visibility", rs.getString("visibility"));
                m.put("status", rs.getString("status"));
                m.put("languageCode", rs.getString("language_code"));
                m.put("categoryName", rs.getString("category_name"));
                m.put("aiIndexingAllowed", rs.getBoolean("ai_indexing_allowed"));
                return m;
            },
            params.toArray()
        );
    }

    @Override
    public void updateImportedArchiveFields(UUID archiveRecordId, String title, String description, UUID updatedBy) {
        jdbcTemplate.update(
            "UPDATE archive_records SET title = COALESCE(?, title), description = COALESCE(?, description), updated_by = ?, updated_at = NOW() WHERE id = ?",
            title, description, updatedBy, archiveRecordId
        );
    }

    private List<SyncChange> findSyncChangesForJob(UUID syncJobId) {
        return jdbcTemplate.query("SELECT * FROM synchronization_changes WHERE sync_job_id = ?", this::mapSyncChange, syncJobId);
    }

    private Institution mapInstitution(ResultSet rs, int rn) throws SQLException {
        return new Institution(
            rs.getObject("id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getString("name"),
            InstitutionType.valueOf(rs.getString("institution_type")),
            rs.getString("description"),
            rs.getString("website"),
            rs.getString("country"),
            rs.getString("location_summary"),
            rs.getString("contact_email"),
            rs.getString("external_identifier"),
            rs.getBoolean("public_visible"),
            rs.getObject("created_by", UUID.class),
            toInstant(rs.getTimestamp("created_at")),
            toInstant(rs.getTimestamp("updated_at"))
        );
    }

    private IntegrationConnection mapConnection(ResultSet rs, int rn) throws SQLException {
        return new IntegrationConnection(
            rs.getObject("id", UUID.class),
            rs.getObject("institution_id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getString("connection_name"),
            RepositoryProtocol.valueOf(rs.getString("protocol")),
            rs.getString("base_url"),
            AuthenticationType.valueOf(rs.getString("authentication_type")),
            rs.getString("credential_reference"),
            rs.getBoolean("has_cred"),
            rs.getString("metadata_format"),
            rs.getString("default_language"),
            rs.getBoolean("enabled"),
            rs.getBoolean("allow_local_mock"),
            SyncFrequency.valueOf(rs.getString("sync_frequency")),
            ConnectionHealthStatus.valueOf(rs.getString("health_status")),
            toInstant(rs.getTimestamp("last_successful_sync_at")),
            rs.getString("last_failure_message"),
            rs.getObject("created_by", UUID.class),
            toInstant(rs.getTimestamp("created_at")),
            toInstant(rs.getTimestamp("updated_at"))
        );
    }

    private MetadataMappingProfile mapMappingProfile(ResultSet rs, int rn) throws SQLException {
        UUID id = rs.getObject("id", UUID.class);
        List<MappingRule> rules = jdbcTemplate.query(
            "SELECT * FROM metadata_mapping_rules WHERE profile_id = ? ORDER BY sort_order ASC",
            (rr, rrn) -> new MappingRule(
                rr.getObject("id", UUID.class),
                rr.getObject("profile_id", UUID.class),
                rr.getString("source_field"),
                rr.getString("target_field"),
                rr.getString("transform_type"),
                rr.getBoolean("required"),
                rr.getString("default_value"),
                rr.getInt("sort_order")
            ),
            id
        );
        return new MetadataMappingProfile(
            id,
            rs.getObject("organization_id", UUID.class),
            rs.getObject("institution_id", UUID.class),
            rs.getString("profile_name"),
            rs.getString("source_format"),
            rs.getInt("version_number"),
            rs.getBoolean("active"),
            rules,
            rs.getObject("created_by", UUID.class),
            toInstant(rs.getTimestamp("created_at"))
        );
    }

    private HarvestJob mapHarvestJob(ResultSet rs, int rn) throws SQLException {
        return new HarvestJob(
            rs.getObject("id", UUID.class),
            rs.getObject("connection_id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getString("set_spec"),
            rs.getString("metadata_prefix"),
            rs.getString("from_date"),
            rs.getString("until_date"),
            HarvestJobStatus.valueOf(rs.getString("status")),
            rs.getInt("discovered_count"),
            rs.getInt("processed_count"),
            rs.getInt("failed_count"),
            rs.getInt("retry_count"),
            rs.getString("resumption_token"),
            rs.getString("last_error"),
            toInstant(rs.getTimestamp("started_at")),
            toInstant(rs.getTimestamp("completed_at")),
            rs.getObject("created_by", UUID.class),
            toInstant(rs.getTimestamp("created_at"))
        );
    }

    private ExternalMetadataRecord mapExternalRecord(ResultSet rs, int rn) throws SQLException {
        return new ExternalMetadataRecord(
            rs.getObject("id", UUID.class),
            rs.getObject("connection_id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getString("external_identifier"),
            rs.getString("metadata_format"),
            rs.getString("original_metadata"),
            readMap(rs.getString("normalized_metadata")),
            readMap(rs.getString("unknown_fields")),
            readStringList(rs.getString("validation_warnings")),
            rs.getString("metadata_hash"),
            ExternalRecordStatus.valueOf(rs.getString("record_status")),
            rs.getObject("duplicate_archive_record_id", UUID.class),
            rs.getString("rights_statement"),
            rs.getString("attribution"),
            rs.getString("source_url"),
            rs.getString("source_updated_at"),
            toInstant(rs.getTimestamp("harvested_at"))
        );
    }

    private ImportJob mapImportJob(ResultSet rs, int rn) throws SQLException {
        return new ImportJob(
            rs.getObject("id", UUID.class),
            rs.getObject("external_metadata_record_id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getObject("collection_id", UUID.class),
            rs.getObject("mapping_profile_id", UUID.class),
            ExternalRecordStatus.valueOf(rs.getString("status")),
            rs.getBoolean("duplicate_detected"),
            readMap(rs.getString("proposed_payload")),
            rs.getString("review_notes"),
            rs.getObject("reviewed_by", UUID.class),
            toInstant(rs.getTimestamp("reviewed_at")),
            rs.getObject("imported_archive_record_id", UUID.class),
            rs.getObject("created_by", UUID.class),
            toInstant(rs.getTimestamp("created_at"))
        );
    }

    private ImportedRecordMapping mapImportedMapping(ResultSet rs, int rn) throws SQLException {
        return new ImportedRecordMapping(
            rs.getObject("id", UUID.class),
            rs.getObject("connection_id", UUID.class),
            rs.getObject("external_metadata_record_id", UUID.class),
            rs.getObject("archive_record_id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getString("mapping_status"),
            rs.getInt("mapping_version"),
            readStringList(rs.getString("externally_managed_fields")),
            toInstant(rs.getTimestamp("imported_at")),
            toInstant(rs.getTimestamp("last_synchronized_at"))
        );
    }

    private ExternalReference mapExternalRef(ResultSet rs, int rn) throws SQLException {
        return new ExternalReference(
            rs.getObject("id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getObject("archive_record_id", UUID.class),
            rs.getString("source_institution"),
            rs.getString("external_identifier"),
            rs.getString("source_url"),
            ReferenceType.valueOf(rs.getString("reference_type")),
            rs.getString("attribution"),
            rs.getString("rights_statement"),
            ReferenceAccessStatus.valueOf(rs.getString("access_status")),
            rs.getObject("created_by", UUID.class),
            toInstant(rs.getTimestamp("created_at"))
        );
    }

    private IiifManifestRecord mapIiifManifest(ResultSet rs, int rn) throws SQLException {
        return new IiifManifestRecord(
            rs.getObject("id", UUID.class),
            rs.getObject("connection_id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getString("manifest_url"),
            rs.getString("iiif_version"),
            rs.getString("label"),
            rs.getString("attribution"),
            rs.getString("license_url"),
            rs.getString("description"),
            rs.getInt("canvas_count"),
            readListOfMaps(rs.getString("manifest_metadata")),
            readCanvasList(rs.getString("canvases")),
            toInstant(rs.getTimestamp("validated_at")),
            rs.getObject("created_by", UUID.class)
        );
    }

    private SyncChange mapSyncChange(ResultSet rs, int rn) throws SQLException {
        return new SyncChange(
            rs.getObject("id", UUID.class),
            rs.getObject("sync_job_id", UUID.class),
            rs.getObject("imported_mapping_id", UUID.class),
            rs.getString("field_name"),
            rs.getString("previous_value"),
            rs.getString("external_value"),
            rs.getBoolean("internal_protected"),
            SyncResolutionStatus.valueOf(rs.getString("resolution_status")),
            rs.getObject("resolved_by", UUID.class),
            toInstant(rs.getTimestamp("resolved_at"))
        );
    }

    private ExportJob mapExportJob(ResultSet rs, int rn) throws SQLException {
        return new ExportJob(
            rs.getObject("id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getObject("requested_by", UUID.class),
            rs.getObject("collection_id", UUID.class),
            ExportFormat.valueOf(rs.getString("format")),
            readMap(rs.getString("filter_criteria")),
            ExportStatus.valueOf(rs.getString("status")),
            rs.getInt("record_count"),
            rs.getString("content_payload"),
            rs.getString("storage_key"),
            toInstant(rs.getTimestamp("expires_at")),
            toInstant(rs.getTimestamp("created_at")),
            toInstant(rs.getTimestamp("downloaded_at"))
        );
    }

    private Instant toInstant(Timestamp ts) { return ts != null ? ts.toInstant() : null; }
    private Timestamp toTs(Instant i) { return i != null ? Timestamp.from(i) : null; }

    private String toJson(Object val) {
        try { return objectMapper.writeValueAsString(val); } catch (Exception e) { return "{}"; }
    }

    private Map<String, Object> readMap(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return Map.of(); }
    }

    private List<String> readStringList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return List.of(); }
    }

    private List<Map<String, Object>> readListOfMaps(String json) {
        if (json == null || json.isBlank()) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return List.of(); }
    }

    private List<IiifCanvas> readCanvasList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception e) { return List.of(); }
    }
}
