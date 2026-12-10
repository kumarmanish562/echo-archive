package com.echoarchive.interoperability.application.exporting;

import com.echoarchive.interoperability.application.connection.InstitutionAndConnectionService;
import com.echoarchive.interoperability.config.InteroperabilityProperties;
import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.*;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;
import com.echoarchive.interoperability.domain.port.InteroperabilityAuthorizationPort;
import com.echoarchive.interoperability.domain.port.InteroperabilityRepository;
import com.echoarchive.interoperability.infrastructure.iiif.IiifRepositoryAdapter;
import com.echoarchive.interoperability.infrastructure.security.AesCredentialCipher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Coordinates metadata exports, external references, IIIF presentation manifest validation,
 * metadata mapping profiles, scoped API keys, and audit queries.
 */
@Service
public class InteroperabilityExportAndRefService {

    private final InteroperabilityRepository repository;
    private final InteroperabilityAuthorizationPort authorizationPort;
    private final InstitutionAndConnectionService connectionService;
    private final IiifRepositoryAdapter iiifAdapter;
    private final MetadataExportService exportSerializer;
    private final InteroperabilityProperties properties;
    private final SecureRandom secureRandom = new SecureRandom();

    public InteroperabilityExportAndRefService(
        InteroperabilityRepository repository,
        InteroperabilityAuthorizationPort authorizationPort,
        InstitutionAndConnectionService connectionService,
        IiifRepositoryAdapter iiifAdapter,
        MetadataExportService exportSerializer,
        InteroperabilityProperties properties
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.connectionService = connectionService;
        this.iiifAdapter = iiifAdapter;
        this.exportSerializer = exportSerializer;
        this.properties = properties;
    }

    @Transactional
    public MetadataMappingProfile createMappingProfile(
        UUID userId,
        boolean platformAdmin,
        UUID organizationId,
        UUID institutionId,
        String profileName,
        String sourceFormat,
        List<MappingRule> rules
    ) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "integration.metadata.mapping.manage", platformAdmin);
        UUID profileId = UUID.randomUUID();
        List<MappingRule> normalizedRules = rules.stream()
            .map(r -> new MappingRule(
                UUID.randomUUID(), profileId, r.sourceField(), r.targetField(),
                r.transformType() != null ? r.transformType() : "DIRECT",
                r.required(), r.defaultValue(), r.sortOrder()
            ))
            .toList();
        return repository.saveMappingProfile(new MetadataMappingProfile(
            profileId, organizationId, institutionId, profileName.trim(),
            sourceFormat, 1, true, normalizedRules, userId, Instant.now()
        ));
    }

    public List<MetadataMappingProfile> listMappingProfiles(UUID userId, boolean platformAdmin, UUID organizationId) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "integration.organization.read", platformAdmin);
        return repository.findMappingProfilesByOrganization(organizationId);
    }

    @Transactional
    public IiifManifestRecord validateAndStoreIiifManifest(
        UUID userId,
        boolean platformAdmin,
        UUID organizationId,
        UUID connectionId,
        String manifestUrl,
        boolean allowLocalMock
    ) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "integration.connection.test", platformAdmin);
        IntegrationConnection conn = connectionId != null
            ? connectionService.requireAuthorizedConnection(userId, platformAdmin, connectionId, "integration.connection.test")
            : null;
        String secret = conn != null ? connectionService.decryptActiveSecret(conn.id()) : null;
        boolean effectiveMockAllowed = conn != null ? conn.allowLocalMock() : allowLocalMock;

        IiifManifestRecord parsed = iiifAdapter.fetchAndParseManifest(
            manifestUrl, effectiveMockAllowed, connectionId, organizationId, userId, conn, secret
        );
        IiifManifestRecord saved = repository.saveIiifManifest(parsed);
        repository.appendAuditLog(
            organizationId, userId, "IIIF_MANIFEST_VALIDATED",
            "IIIF_MANIFEST", saved.id(),
            Map.of("iiifVersion", saved.iiifVersion(), "canvasCount", saved.canvasCount())
        );
        return saved;
    }

    public List<IiifManifestRecord> listIiifManifests(UUID userId, boolean platformAdmin, UUID organizationId) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "integration.organization.read", platformAdmin);
        return repository.findIiifManifestsByOrganization(organizationId, 50);
    }

    @Transactional
    public ExternalReference createExternalReference(UUID userId, boolean platformAdmin, ExternalReference input) {
        authorizationPort.assertOrganizationPermission(userId, input.organizationId(), "integration.connection.create", platformAdmin);
        ExternalReference saved = repository.saveExternalReference(new ExternalReference(
            UUID.randomUUID(), input.organizationId(), input.archiveRecordId(),
            input.sourceInstitution(), input.externalIdentifier(), input.sourceUrl(),
            input.referenceType() != null ? input.referenceType() : ReferenceType.RELATED_SOURCE,
            input.attribution(), input.rightsStatement(),
            input.accessStatus() != null ? input.accessStatus() : ReferenceAccessStatus.PUBLIC,
            userId, Instant.now()
        ));
        repository.appendAuditLog(
            saved.organizationId(), userId, "EXTERNAL_REFERENCE_CREATED",
            "EXTERNAL_REFERENCE", saved.id(), Map.of("sourceInstitution", saved.sourceInstitution())
        );
        return saved;
    }

    public List<ExternalReference> listExternalReferences(UUID userId, boolean platformAdmin, UUID organizationId) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "integration.organization.read", platformAdmin);
        return repository.findExternalReferencesByOrganization(organizationId);
    }

    @Transactional
    public void deleteExternalReference(UUID userId, boolean platformAdmin, UUID id) {
        ExternalReference existing = repository.findExternalReferenceById(id)
            .orElseThrow(() -> new IllegalArgumentException("External reference not found: " + id));
        authorizationPort.assertOrganizationPermission(userId, existing.organizationId(), "integration.connection.delete", platformAdmin);
        repository.deleteExternalReference(id);
    }

    @Transactional
    public ExportJob createExport(
        UUID userId,
        boolean platformAdmin,
        UUID organizationId,
        UUID collectionId,
        ExportFormat format,
        boolean publicOnly
    ) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "integration.export.create", platformAdmin);
        int maxRecords = Math.max(1, properties.getExportMaxRecords());
        List<Map<String, Object>> records = repository.findExportableArchiveRecords(organizationId, collectionId, publicOnly, maxRecords);

        String instName = repository.findInstitutionsForUser(userId, platformAdmin).stream()
            .filter(i -> organizationId.equals(i.organizationId()))
            .map(Institution::name)
            .findFirst()
            .orElse("EchoArchive Institution");

        String payload = exportSerializer.serialize(format, instName, records);
        Instant expiresAt = Instant.now().plus(Math.max(1, properties.getExportRetentionDays()), ChronoUnit.DAYS);
        UUID exportId = UUID.randomUUID();
        String storageKey = "exports/" + organizationId + "/" + exportId + "." + format.name().toLowerCase(Locale.ROOT);

        ExportJob saved = repository.saveExportJob(new ExportJob(
            exportId, organizationId, userId, collectionId, format,
            Map.of("publicOnly", publicOnly),
            ExportStatus.COMPLETED, records.size(), payload, storageKey, expiresAt, Instant.now(), null
        ));
        repository.appendAuditLog(
            organizationId, userId, "METADATA_EXPORT_CREATED",
            "EXPORT_JOB", saved.id(), Map.of("format", format.name(), "recordCount", records.size())
        );
        return saved;
    }

    @Transactional
    public ExportJob downloadExport(UUID userId, boolean platformAdmin, UUID exportId) {
        ExportJob job = repository.findExportJobById(exportId)
            .orElseThrow(() -> new IllegalArgumentException("Export job not found: " + exportId));
        authorizationPort.assertOrganizationPermission(userId, job.organizationId(), "integration.export.download", platformAdmin);
        if (job.status() == ExportStatus.EXPIRED || (job.expiresAt() != null && Instant.now().isAfter(job.expiresAt()))) {
            throw new AccessDeniedException("Export download link has expired");
        }
        repository.markExportDownloaded(exportId);
        return job;
    }

    public List<ExportJob> listExports(UUID userId, boolean platformAdmin, UUID organizationId) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "integration.export.download", platformAdmin);
        return repository.findExportJobsByOrganization(organizationId, 50);
    }

    @Transactional
    public IssuedApiKey issueApiKey(UUID userId, boolean platformAdmin, UUID organizationId, String keyName, List<String> scopes) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "integration.api_key.manage", platformAdmin);
        byte[] rawBytes = new byte[24];
        secureRandom.nextBytes(rawBytes);
        String rawKey = "eak_" + Base64.getUrlEncoder().withoutPadding().encodeToString(rawBytes);
        String prefix = rawKey.substring(0, 12);
        String hash = AesCredentialCipher.sha256Hex(rawKey);
        IntegrationApiKey meta = repository.saveApiKey(
            UUID.randomUUID(), organizationId, keyName.trim(), prefix, hash,
            scopes != null ? scopes : List.of("metadata:read"),
            Instant.now().plus(180, ChronoUnit.DAYS), userId
        );
        repository.appendAuditLog(
            organizationId, userId, "API_KEY_ISSUED",
            "INTEGRATION_API_KEY", meta.id(), Map.of("keyPrefix", prefix)
        );
        return new IssuedApiKey(meta, rawKey);
    }

    public List<IntegrationApiKey> listApiKeys(UUID userId, boolean platformAdmin, UUID organizationId) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "integration.api_key.manage", platformAdmin);
        return repository.findApiKeysByOrganization(organizationId);
    }

    @Transactional
    public void revokeApiKey(UUID userId, boolean platformAdmin, UUID organizationId, UUID keyId) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "integration.api_key.manage", platformAdmin);
        repository.revokeApiKey(keyId);
        repository.appendAuditLog(organizationId, userId, "API_KEY_REVOKED", "INTEGRATION_API_KEY", keyId, Map.of());
    }

    public List<IntegrationAuditEntry> listAuditLogs(UUID userId, boolean platformAdmin, UUID organizationId) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "integration.audit.read", platformAdmin);
        return repository.findAuditLogsByOrganization(organizationId, 100);
    }
}
