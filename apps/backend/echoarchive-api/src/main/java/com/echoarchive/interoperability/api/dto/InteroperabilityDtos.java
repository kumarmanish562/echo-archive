package com.echoarchive.interoperability.api.dto;

import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.*;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.MappingRule;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public final class InteroperabilityDtos {

    private InteroperabilityDtos() {}

    public record CreateInstitutionRequest(
        @NotNull UUID organizationId,
        @NotBlank @Size(max = 250) String name,
        @NotNull InstitutionType institutionType,
        @Size(max = 2000) String description,
        @Size(max = 500) String website,
        @Size(max = 100) String country,
        @Size(max = 300) String locationSummary,
        @Size(max = 255) String contactEmail,
        @Size(max = 150) String externalIdentifier,
        boolean publicVisible
    ) {}

    public record AssignInstitutionMemberRequest(
        @NotNull UUID userId,
        @NotBlank @Size(max = 50) String roleCode
    ) {}

    public record RegisterConnectionRequest(
        @NotNull UUID institutionId,
        @NotNull UUID organizationId,
        @NotBlank @Size(max = 250) String connectionName,
        @NotNull RepositoryProtocol protocol,
        @NotBlank @Size(max = 1000) String baseUrl,
        AuthenticationType authenticationType,
        String credentialSecret,
        @Size(max = 50) String metadataFormat,
        @Size(max = 20) String defaultLanguage,
        boolean allowLocalMock,
        SyncFrequency syncFrequency
    ) {}

    public record RotateCredentialRequest(@NotBlank String newSecret) {}

    public record ExecuteHarvestRequest(
        @Size(max = 200) String setSpec,
        @Size(max = 50) String metadataPrefix,
        @Size(max = 40) String fromDate,
        @Size(max = 40) String untilDate,
        UUID mappingProfileId
    ) {}

    public record QueueImportRequest(
        @NotNull UUID externalRecordId,
        UUID collectionId,
        UUID mappingProfileId
    ) {}

    public record ReviewImportRequest(
        boolean approve,
        @Size(max = 2000) String reviewNotes
    ) {}

    public record RunSyncRequest(SyncMode syncMode) {}

    public record ResolveSyncConflictRequest(
        @NotNull UUID organizationId,
        boolean acceptExternal
    ) {}

    public record CreateMappingProfileRequest(
        @NotNull UUID organizationId,
        UUID institutionId,
        @NotBlank @Size(max = 200) String profileName,
        @NotBlank @Size(max = 50) String sourceFormat,
        @NotNull List<MappingRule> rules
    ) {}

    public record ValidateIiifRequest(
        @NotNull UUID organizationId,
        UUID connectionId,
        @NotBlank @Size(max = 1000) String manifestUrl,
        boolean allowLocalMock
    ) {}

    public record CreateExternalReferenceRequest(
        @NotNull UUID organizationId,
        UUID archiveRecordId,
        @NotBlank @Size(max = 250) String sourceInstitution,
        @NotBlank @Size(max = 300) String externalIdentifier,
        @NotBlank @Size(max = 1000) String sourceUrl,
        ReferenceType referenceType,
        @NotBlank @Size(max = 1000) String attribution,
        @Size(max = 1000) String rightsStatement,
        ReferenceAccessStatus accessStatus
    ) {}

    public record CreateExportRequest(
        @NotNull UUID organizationId,
        UUID collectionId,
        @NotNull ExportFormat format,
        boolean publicOnly
    ) {}

    public record IssueApiKeyRequest(
        @NotNull UUID organizationId,
        @NotBlank @Size(max = 150) String keyName,
        List<String> scopes
    ) {}
}
