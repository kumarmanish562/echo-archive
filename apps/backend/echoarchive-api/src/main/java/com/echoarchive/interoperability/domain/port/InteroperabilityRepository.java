package com.echoarchive.interoperability.domain.port;

import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.*;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface InteroperabilityRepository {

    Institution saveInstitution(Institution institution);
    Optional<Institution> findInstitutionById(UUID id);
    List<Institution> findInstitutionsForUser(UUID userId, boolean platformAdmin);
    InstitutionMember saveInstitutionMember(InstitutionMember member);
    List<InstitutionMember> findInstitutionMembers(UUID institutionId);

    IntegrationConnection saveConnection(IntegrationConnection connection);
    Optional<IntegrationConnection> findConnectionById(UUID id);
    List<IntegrationConnection> findConnectionsForOrganization(UUID organizationId);
    List<IntegrationConnection> findAllConnectionsForUser(UUID userId, boolean platformAdmin);
    void updateConnectionHealth(UUID connectionId, ConnectionHealthStatus status, String failureMessage, Instant lastSyncAt);
    void deleteOrDisableConnection(UUID connectionId);

    void saveEncryptedCredential(EncryptedCredential credential);
    Optional<EncryptedCredential> findActiveCredentialForConnection(UUID connectionId);

    MetadataMappingProfile saveMappingProfile(MetadataMappingProfile profile);
    Optional<MetadataMappingProfile> findMappingProfileById(UUID id);
    List<MetadataMappingProfile> findMappingProfilesByOrganization(UUID organizationId);

    HarvestJob saveHarvestJob(HarvestJob job);
    Optional<HarvestJob> findHarvestJobById(UUID id);
    List<HarvestJob> findHarvestJobsByConnection(UUID connectionId, int limit);
    void saveHarvestCheckpoint(HarvestCheckpoint checkpoint);
    Optional<HarvestCheckpoint> findHarvestCheckpoint(UUID connectionId);

    ExternalMetadataRecord saveExternalRecord(ExternalMetadataRecord record);
    Optional<ExternalMetadataRecord> findExternalRecordById(UUID id);
    Optional<ExternalMetadataRecord> findExternalRecordByConnectionAndIdentifier(UUID connectionId, String externalId);
    List<ExternalMetadataRecord> findExternalRecordsByConnection(UUID connectionId, int limit);
    Optional<UUID> findDuplicateArchiveRecordId(UUID organizationId, String externalIdentifier, String title);

    ImportJob saveImportJob(ImportJob job);
    Optional<ImportJob> findImportJobById(UUID id);
    List<ImportJob> findImportJobsByOrganization(UUID organizationId, int limit);

    ImportedRecordMapping saveImportedMapping(ImportedRecordMapping mapping);
    Optional<ImportedRecordMapping> findImportedMappingByExternalRecordId(UUID externalRecordId);
    List<ImportedRecordMapping> findImportedMappingsByConnection(UUID connectionId);

    ExternalReference saveExternalReference(ExternalReference reference);
    List<ExternalReference> findExternalReferencesByOrganization(UUID organizationId);
    Optional<ExternalReference> findExternalReferenceById(UUID id);
    void deleteExternalReference(UUID id);

    IiifManifestRecord saveIiifManifest(IiifManifestRecord manifest);
    Optional<IiifManifestRecord> findIiifManifestById(UUID id);
    List<IiifManifestRecord> findIiifManifestsByOrganization(UUID organizationId, int limit);

    SynchronizationJob saveSynchronizationJob(SynchronizationJob job);
    List<SynchronizationJob> findSynchronizationJobsByConnection(UUID connectionId, int limit);
    Optional<SyncChange> findSyncChangeById(UUID changeId);
    SyncChange updateSyncChangeResolution(UUID changeId, SyncResolutionStatus status, UUID resolvedBy);

    ExportJob saveExportJob(ExportJob job);
    Optional<ExportJob> findExportJobById(UUID id);
    List<ExportJob> findExportJobsByOrganization(UUID organizationId, int limit);
    void markExportDownloaded(UUID exportId);

    IntegrationApiKey saveApiKey(UUID id, UUID organizationId, String keyName, String keyPrefix, String keyHash, List<String> scopes, Instant expiresAt, UUID createdBy);
    List<IntegrationApiKey> findApiKeysByOrganization(UUID organizationId);
    void revokeApiKey(UUID apiKeyId);

    void appendAuditLog(UUID organizationId, UUID actorUserId, String action, String targetType, UUID targetId, Map<String, Object> metadata);
    List<IntegrationAuditEntry> findAuditLogsByOrganization(UUID organizationId, int limit);

    List<Map<String, Object>> findExportableArchiveRecords(UUID organizationId, UUID collectionId, boolean publicOnly, int limit);
    void updateImportedArchiveFields(UUID archiveRecordId, String title, String description, UUID updatedBy);
}
