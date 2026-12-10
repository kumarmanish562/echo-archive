package com.echoarchive.interoperability.domain.model;

import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class InteroperabilityModels {

    private InteroperabilityModels() {}

    public record Institution(
        UUID id,
        UUID organizationId,
        String name,
        InstitutionType institutionType,
        String description,
        String website,
        String country,
        String locationSummary,
        String contactEmail,
        String externalIdentifier,
        boolean publicVisible,
        UUID createdBy,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record InstitutionMember(
        UUID id,
        UUID institutionId,
        UUID userId,
        String roleCode,
        boolean active,
        Instant createdAt
    ) {}

    public record IntegrationConnection(
        UUID id,
        UUID institutionId,
        UUID organizationId,
        String connectionName,
        RepositoryProtocol protocol,
        String baseUrl,
        AuthenticationType authenticationType,
        String credentialReference,
        boolean credentialConfigured,
        String metadataFormat,
        String defaultLanguage,
        boolean enabled,
        boolean allowLocalMock,
        SyncFrequency syncFrequency,
        ConnectionHealthStatus healthStatus,
        Instant lastSuccessfulSyncAt,
        String lastFailureMessage,
        UUID createdBy,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record EncryptedCredential(
        UUID id,
        UUID connectionId,
        int keyVersion,
        AuthenticationType credentialType,
        String encryptedSecret,
        String ivBase64,
        boolean active,
        Instant rotatedAt,
        UUID createdBy,
        Instant createdAt
    ) {}

    public record ConnectionTestResult(
        UUID connectionId,
        boolean reachable,
        ConnectionHealthStatus healthStatus,
        String repositoryName,
        String protocolVersion,
        long latencyMs,
        String message
    ) {}

    public record RepositoryCapabilities(
        UUID connectionId,
        String repositoryName,
        String protocolVersion,
        List<String> metadataFormats,
        List<String> availableSets,
        String deletedRecordPolicy,
        boolean incrementalSupported
    ) {}

    public record HarvestRequest(
        IntegrationConnection connection,
        String resolvedCredential,
        String setSpec,
        String metadataPrefix,
        String fromDate,
        String untilDate,
        String resumptionToken,
        int pageSize
    ) {}

    public record HarvestedItem(
        String externalIdentifier,
        String metadataFormat,
        String rawPayload,
        boolean deletedAtSource,
        String sourceDatestamp,
        String sourceUrl,
        Map<String, Object> parsedFields,
        Map<String, Object> unknownFields,
        String rightsStatement,
        String attribution
    ) {}

    public record HarvestPage(
        List<HarvestedItem> items,
        String nextResumptionToken,
        String latestDatestamp
    ) {}

    public record HarvestJob(
        UUID id,
        UUID connectionId,
        UUID organizationId,
        String setSpec,
        String metadataPrefix,
        String fromDate,
        String untilDate,
        HarvestJobStatus status,
        int discoveredCount,
        int processedCount,
        int failedCount,
        int retryCount,
        String resumptionToken,
        String lastError,
        Instant startedAt,
        Instant completedAt,
        UUID createdBy,
        Instant createdAt
    ) {}

    public record HarvestCheckpoint(
        UUID connectionId,
        String metadataPrefix,
        String lastResumptionToken,
        String lastDatestamp,
        Instant updatedAt
    ) {}

    public record MappingRule(
        UUID id,
        UUID profileId,
        String sourceField,
        String targetField,
        String transformType,
        boolean required,
        String defaultValue,
        int sortOrder
    ) {}

    public record MetadataMappingProfile(
        UUID id,
        UUID organizationId,
        UUID institutionId,
        String profileName,
        String sourceFormat,
        int versionNumber,
        boolean active,
        List<MappingRule> rules,
        UUID createdBy,
        Instant createdAt
    ) {}

    public record ExternalMetadataRecord(
        UUID id,
        UUID connectionId,
        UUID organizationId,
        String externalIdentifier,
        String metadataFormat,
        String originalMetadata,
        Map<String, Object> normalizedMetadata,
        Map<String, Object> unknownFields,
        List<String> validationWarnings,
        String metadataHash,
        ExternalRecordStatus recordStatus,
        UUID duplicateArchiveRecordId,
        String rightsStatement,
        String attribution,
        String sourceUrl,
        String sourceUpdatedAt,
        Instant harvestedAt
    ) {}

    public record ImportPreview(
        UUID externalRecordId,
        String externalIdentifier,
        String sourceInstitution,
        String proposedTitle,
        String proposedLanguage,
        String proposedDateExpression,
        String rightsStatement,
        boolean duplicateDetected,
        UUID duplicateArchiveRecordId,
        List<String> validationWarnings,
        Map<String, Object> proposedPayload,
        Map<String, Object> preservedUnknownFields
    ) {}

    public record ImportJob(
        UUID id,
        UUID externalMetadataRecordId,
        UUID organizationId,
        UUID collectionId,
        UUID mappingProfileId,
        ExternalRecordStatus status,
        boolean duplicateDetected,
        Map<String, Object> proposedPayload,
        String reviewNotes,
        UUID reviewedBy,
        Instant reviewedAt,
        UUID importedArchiveRecordId,
        UUID createdBy,
        Instant createdAt
    ) {}

    public record ImportedRecordMapping(
        UUID id,
        UUID connectionId,
        UUID externalMetadataRecordId,
        UUID archiveRecordId,
        UUID organizationId,
        String mappingStatus,
        int mappingVersion,
        List<String> externallyManagedFields,
        Instant importedAt,
        Instant lastSynchronizedAt
    ) {}

    public record ExternalReference(
        UUID id,
        UUID organizationId,
        UUID archiveRecordId,
        String sourceInstitution,
        String externalIdentifier,
        String sourceUrl,
        ReferenceType referenceType,
        String attribution,
        String rightsStatement,
        ReferenceAccessStatus accessStatus,
        UUID createdBy,
        Instant createdAt
    ) {}

    public record IiifCanvas(
        String id,
        String label,
        String imageServiceUrl,
        String imageUrl,
        Integer width,
        Integer height
    ) {}

    public record IiifManifestRecord(
        UUID id,
        UUID connectionId,
        UUID organizationId,
        String manifestUrl,
        String iiifVersion,
        String label,
        String attribution,
        String licenseUrl,
        String description,
        int canvasCount,
        List<Map<String, Object>> metadataEntries,
        List<IiifCanvas> canvases,
        Instant validatedAt,
        UUID createdBy
    ) {}

    public record SyncChange(
        UUID id,
        UUID syncJobId,
        UUID importedMappingId,
        String fieldName,
        String previousValue,
        String externalValue,
        boolean internalProtected,
        SyncResolutionStatus resolutionStatus,
        UUID resolvedBy,
        Instant resolvedAt
    ) {}

    public record SynchronizationJob(
        UUID id,
        UUID connectionId,
        UUID organizationId,
        SyncMode syncMode,
        SyncJobStatus status,
        int changesDetected,
        int conflictsDetected,
        int appliedCount,
        String lastError,
        List<SyncChange> changes,
        Instant startedAt,
        Instant completedAt,
        UUID createdBy
    ) {}

    public record ExportJob(
        UUID id,
        UUID organizationId,
        UUID requestedBy,
        UUID collectionId,
        ExportFormat format,
        Map<String, Object> filterCriteria,
        ExportStatus status,
        int recordCount,
        String contentPayload,
        String storageKey,
        Instant expiresAt,
        Instant createdAt,
        Instant downloadedAt
    ) {}

    public record IntegrationApiKey(
        UUID id,
        UUID organizationId,
        String keyName,
        String keyPrefix,
        List<String> scopes,
        boolean active,
        Instant expiresAt,
        Instant lastUsedAt,
        UUID createdBy,
        Instant createdAt
    ) {}

    public record IssuedApiKey(
        IntegrationApiKey metadata,
        String rawSecretKey
    ) {}

    public record IntegrationAuditEntry(
        UUID id,
        UUID organizationId,
        UUID actorUserId,
        String action,
        String targetType,
        UUID targetId,
        Map<String, Object> metadata,
        Instant createdAt
    ) {}
}
