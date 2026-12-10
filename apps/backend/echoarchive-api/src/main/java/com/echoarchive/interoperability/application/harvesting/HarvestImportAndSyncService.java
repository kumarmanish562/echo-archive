package com.echoarchive.interoperability.application.harvesting;

import com.echoarchive.archive.domain.model.ArchiveRecord;
import com.echoarchive.archive.domain.repository.ArchiveRecordRepository;
import com.echoarchive.archive.domain.repository.TaxonomyRepository;
import com.echoarchive.archive.domain.service.ArchiveRecordService;
import com.echoarchive.interoperability.application.connection.InstitutionAndConnectionService;
import com.echoarchive.interoperability.application.mapping.MetadataMappingEngine;
import com.echoarchive.interoperability.config.InteroperabilityProperties;
import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.*;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;
import com.echoarchive.interoperability.domain.port.InteroperabilityAuthorizationPort;
import com.echoarchive.interoperability.domain.port.InteroperabilityRepository;
import com.echoarchive.interoperability.infrastructure.security.AesCredentialCipher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

/**
 * Orchestrates resumable harvesting, configurable metadata mapping, controlled import review,
 * and conflict-safe incremental synchronization.
 */
@Service
public class HarvestImportAndSyncService {

    private static final int MAX_PAGES_PER_RUN = 10;

    private final InteroperabilityRepository repository;
    private final InteroperabilityAuthorizationPort authorizationPort;
    private final InstitutionAndConnectionService connectionService;
    private final MetadataMappingEngine mappingEngine;
    private final InteroperabilityProperties properties;
    private final ArchiveRecordService archiveRecordService;
    private final ArchiveRecordRepository archiveRecordRepository;
    private final TaxonomyRepository taxonomyRepository;

    public HarvestImportAndSyncService(
        InteroperabilityRepository repository,
        InteroperabilityAuthorizationPort authorizationPort,
        InstitutionAndConnectionService connectionService,
        MetadataMappingEngine mappingEngine,
        InteroperabilityProperties properties,
        ArchiveRecordService archiveRecordService,
        ArchiveRecordRepository archiveRecordRepository,
        TaxonomyRepository taxonomyRepository
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.connectionService = connectionService;
        this.mappingEngine = mappingEngine;
        this.properties = properties;
        this.archiveRecordService = archiveRecordService;
        this.archiveRecordRepository = archiveRecordRepository;
        this.taxonomyRepository = taxonomyRepository;
    }

    @Transactional
    public HarvestJob executeHarvest(
        UUID userId,
        boolean platformAdmin,
        UUID connectionId,
        String setSpec,
        String metadataPrefix,
        String fromDate,
        String untilDate,
        UUID mappingProfileId
    ) {
        IntegrationConnection conn = connectionService.requireAuthorizedConnection(
            userId, platformAdmin, connectionId, "integration.harvest.execute"
        );
        if (!conn.enabled()) {
            throw new IllegalStateException("Integration connection is disabled");
        }

        String effectivePrefix = metadataPrefix != null && !metadataPrefix.isBlank()
            ? metadataPrefix : conn.metadataFormat();

        HarvestCheckpoint existingCheckpoint = repository.findHarvestCheckpoint(connectionId).orElse(null);
        String startFromDate = (fromDate == null || fromDate.isBlank()) && existingCheckpoint != null
            ? existingCheckpoint.lastDatestamp() : fromDate;

        UUID jobId = UUID.randomUUID();
        Instant startTime = Instant.now();
        HarvestJob runningJob = repository.saveHarvestJob(new HarvestJob(
            jobId, connectionId, conn.organizationId(), setSpec, effectivePrefix,
            startFromDate, untilDate, HarvestJobStatus.RUNNING,
            0, 0, 0, 0, null, null, startTime, null, userId, startTime
        ));

        return runHarvestLoop(conn, runningJob, mappingProfileId, userId, null);
    }

    @Transactional
    public HarvestJob retryHarvestJob(UUID userId, boolean platformAdmin, UUID harvestJobId, UUID mappingProfileId) {
        HarvestJob prior = repository.findHarvestJobById(harvestJobId)
            .orElseThrow(() -> new IllegalArgumentException("Harvest job not found: " + harvestJobId));
        IntegrationConnection conn = connectionService.requireAuthorizedConnection(
            userId, platformAdmin, prior.connectionId(), "integration.harvest.retry"
        );
        return runHarvestLoop(conn, prior, mappingProfileId, userId, prior.resumptionToken());
    }

    private HarvestJob runHarvestLoop(
        IntegrationConnection conn,
        HarvestJob initialJob,
        UUID mappingProfileId,
        UUID actorUserId,
        String initialToken
    ) {
        String secret = connectionService.decryptActiveSecret(conn.id());
        var adapter = connectionService.resolveAdapter(conn.protocol());
        MetadataMappingProfile profile = mappingProfileId != null
            ? repository.findMappingProfileById(mappingProfileId).orElse(null)
            : repository.findMappingProfilesByOrganization(conn.organizationId()).stream().findFirst().orElse(null);

        int discovered = initialJob.discoveredCount();
        int processed = initialJob.processedCount();
        int failed = initialJob.failedCount();
        String token = initialToken;
        String latestDatestamp = initialJob.fromDate();
        HarvestJobStatus finalStatus = HarvestJobStatus.COMPLETED;
        String lastError = null;

        try {
            for (int pageNum = 0; pageNum < MAX_PAGES_PER_RUN; pageNum++) {
                if (processed >= properties.getHarvestMaxRecords()) {
                    finalStatus = HarvestJobStatus.PARTIAL;
                    break;
                }
                HarvestPage page = adapter.harvest(new HarvestRequest(
                    conn, secret, initialJob.setSpec(), initialJob.metadataPrefix(),
                    pageNum == 0 ? initialJob.fromDate() : null,
                    pageNum == 0 ? initialJob.untilDate() : null,
                    token,
                    properties.getHarvestPageSize()
                ));

                if (page.latestDatestamp() != null && (latestDatestamp == null || page.latestDatestamp().compareTo(latestDatestamp) > 0)) {
                    latestDatestamp = page.latestDatestamp();
                }

                for (HarvestedItem item : page.items()) {
                    discovered++;
                    try {
                        persistHarvestedItem(conn, item, profile);
                        processed++;
                    } catch (RuntimeException itemEx) {
                        failed++;
                        lastError = itemEx.getMessage();
                    }
                }

                token = page.nextResumptionToken();
                repository.saveHarvestCheckpoint(new HarvestCheckpoint(
                    conn.id(), initialJob.metadataPrefix(), token, latestDatestamp, Instant.now()
                ));

                if (token == null || token.isBlank()) {
                    break;
                }
                if (pageNum == MAX_PAGES_PER_RUN - 1) {
                    finalStatus = HarvestJobStatus.PARTIAL;
                }
            }
            repository.updateConnectionHealth(conn.id(), ConnectionHealthStatus.HEALTHY, null, Instant.now());
        } catch (RuntimeException ex) {
            finalStatus = HarvestJobStatus.FAILED;
            lastError = ex.getMessage();
            repository.updateConnectionHealth(conn.id(), ConnectionHealthStatus.UNHEALTHY, lastError, null);
        }

        HarvestJob completed = repository.saveHarvestJob(new HarvestJob(
            initialJob.id(), conn.id(), conn.organizationId(), initialJob.setSpec(),
            initialJob.metadataPrefix(), initialJob.fromDate(), initialJob.untilDate(),
            finalStatus, discovered, processed, failed,
            initialJob.retryCount() + (initialToken != null ? 1 : 0),
            token, lastError, initialJob.startedAt(), Instant.now(),
            initialJob.createdBy(), initialJob.createdAt()
        ));

        repository.appendAuditLog(
            conn.organizationId(), actorUserId, "HARVEST_EXECUTED",
            "HARVEST_JOB", completed.id(),
            Map.of("status", finalStatus.name(), "discovered", discovered, "processed", processed)
        );
        return completed;
    }

    private void persistHarvestedItem(IntegrationConnection conn, HarvestedItem item, MetadataMappingProfile profile) {
        if (item.deletedAtSource()) {
            repository.saveExternalRecord(new ExternalMetadataRecord(
                UUID.randomUUID(), conn.id(), conn.organizationId(), item.externalIdentifier(),
                item.metadataFormat(), item.rawPayload(), Map.of(), item.unknownFields(),
                List.of("Record marked deleted at external source."),
                AesCredentialCipher.sha256Hex(item.rawPayload()),
                ExternalRecordStatus.DELETED_AT_SOURCE, null, item.rightsStatement(),
                item.attribution(), item.sourceUrl(), item.sourceDatestamp(), Instant.now()
            ));
            return;
        }

        var mapping = mappingEngine.normalizeAndMap(item, conn.defaultLanguage(), profile);
        String proposedTitle = String.valueOf(mapping.normalizedMetadata().get("title"));
        UUID duplicateId = repository.findDuplicateArchiveRecordId(
            conn.organizationId(), item.externalIdentifier(), proposedTitle
        ).orElse(null);

        List<String> warnings = new ArrayList<>(mapping.validationWarnings());
        if (duplicateId != null) {
            warnings.add("Potential duplicate detected matching existing EchoArchive record: " + duplicateId);
        }

        ExternalRecordStatus status = duplicateId != null
            ? ExternalRecordStatus.READY_FOR_IMPORT
            : ExternalRecordStatus.DISCOVERED;

        repository.saveExternalRecord(new ExternalMetadataRecord(
            UUID.randomUUID(),
            conn.id(),
            conn.organizationId(),
            item.externalIdentifier(),
            item.metadataFormat(),
            item.rawPayload(),
            mapping.normalizedMetadata(),
            mapping.unknownFields(),
            warnings,
            AesCredentialCipher.sha256Hex(item.rawPayload()),
            status,
            duplicateId,
            item.rightsStatement(),
            item.attribution(),
            item.sourceUrl(),
            item.sourceDatestamp(),
            Instant.now()
        ));
    }

    public ImportPreview previewImport(UUID userId, boolean platformAdmin, UUID externalRecordId) {
        ExternalMetadataRecord ext = repository.findExternalRecordById(externalRecordId)
            .orElseThrow(() -> new IllegalArgumentException("External metadata record not found: " + externalRecordId));
        authorizationPort.assertOrganizationPermission(userId, ext.organizationId(), "integration.import.preview", platformAdmin);
        IntegrationConnection conn = repository.findConnectionById(ext.connectionId()).orElse(null);
        String institutionName = conn != null
            ? repository.findInstitutionById(conn.institutionId()).map(Institution::name).orElse(conn.connectionName())
            : "External Repository";

        return new ImportPreview(
            ext.id(),
            ext.externalIdentifier(),
            institutionName,
            String.valueOf(ext.normalizedMetadata().getOrDefault("title", "Untitled")),
            String.valueOf(ext.normalizedMetadata().getOrDefault("language", "en")),
            ext.normalizedMetadata().get("historicalDateExpression") != null
                ? String.valueOf(ext.normalizedMetadata().get("historicalDateExpression")) : null,
            ext.rightsStatement(),
            ext.duplicateArchiveRecordId() != null,
            ext.duplicateArchiveRecordId(),
            ext.validationWarnings(),
            ext.normalizedMetadata(),
            ext.unknownFields()
        );
    }

    @Transactional
    public ImportJob queueImportForReview(
        UUID userId,
        boolean platformAdmin,
        UUID externalRecordId,
        UUID collectionId,
        UUID mappingProfileId
    ) {
        ExternalMetadataRecord ext = repository.findExternalRecordById(externalRecordId)
            .orElseThrow(() -> new IllegalArgumentException("External metadata record not found: " + externalRecordId));
        authorizationPort.assertOrganizationPermission(userId, ext.organizationId(), "integration.import.execute", platformAdmin);

        if (ext.recordStatus() == ExternalRecordStatus.DELETED_AT_SOURCE) {
            throw new IllegalStateException("Cannot import record marked deleted at source");
        }
        // Idempotent check if already imported
        var existingMapping = repository.findImportedMappingByExternalRecordId(ext.id());
        if (existingMapping.isPresent()) {
            throw new IllegalStateException("External record already imported as archive record " + existingMapping.get().archiveRecordId());
        }

        ImportJob job = repository.saveImportJob(new ImportJob(
            UUID.randomUUID(),
            ext.id(),
            ext.organizationId(),
            collectionId,
            mappingProfileId,
            ExternalRecordStatus.PENDING_REVIEW,
            ext.duplicateArchiveRecordId() != null,
            ext.normalizedMetadata(),
            null, null, null, null,
            userId,
            Instant.now()
        ));
        repository.appendAuditLog(
            ext.organizationId(), userId, "IMPORT_QUEUED_FOR_REVIEW",
            "IMPORT_JOB", job.id(), Map.of("externalRecordId", ext.id().toString())
        );
        return job;
    }

    @Transactional
    public ImportJob reviewImport(
        UUID reviewerId,
        boolean platformAdmin,
        UUID importJobId,
        boolean approve,
        String reviewNotes
    ) {
        ImportJob job = repository.findImportJobById(importJobId)
            .orElseThrow(() -> new IllegalArgumentException("Import job not found: " + importJobId));
        authorizationPort.assertOrganizationPermission(reviewerId, job.organizationId(), "integration.import.review", platformAdmin);

        ExternalMetadataRecord ext = repository.findExternalRecordById(job.externalMetadataRecordId())
            .orElseThrow(() -> new IllegalArgumentException("External metadata record not found"));

        if (!approve) {
            ImportJob rejected = repository.saveImportJob(new ImportJob(
                job.id(), job.externalMetadataRecordId(), job.organizationId(), job.collectionId(),
                job.mappingProfileId(), ExternalRecordStatus.REJECTED, job.duplicateDetected(),
                job.proposedPayload(), reviewNotes, reviewerId, Instant.now(),
                null, job.createdBy(), job.createdAt()
            ));
            repository.appendAuditLog(
                job.organizationId(), reviewerId, "IMPORT_REJECTED",
                "IMPORT_JOB", job.id(), Map.of()
            );
            return rejected;
        }

        UUID importedArchiveId = createDraftArchiveRecordFromExternal(reviewerId, job, ext);
        repository.saveImportedMapping(new ImportedRecordMapping(
            UUID.randomUUID(),
            ext.connectionId(),
            ext.id(),
            importedArchiveId,
            job.organizationId(),
            "ACTIVE",
            1,
            List.of("description"),
            Instant.now(),
            Instant.now()
        ));
        repository.saveExternalReference(new ExternalReference(
            UUID.randomUUID(),
            job.organizationId(),
            importedArchiveId,
            Optional.ofNullable(ext.attribution()).orElse("External Repository"),
            ext.externalIdentifier(),
            Optional.ofNullable(ext.sourceUrl()).orElse("urn:external:" + ext.externalIdentifier()),
            ReferenceType.ORIGINAL_SOURCE,
            Optional.ofNullable(ext.attribution()).orElse("External attribution preserved"),
            ext.rightsStatement(),
            ReferenceAccessStatus.PUBLIC,
            reviewerId,
            Instant.now()
        ));

        ImportJob approved = repository.saveImportJob(new ImportJob(
            job.id(), job.externalMetadataRecordId(), job.organizationId(), job.collectionId(),
            job.mappingProfileId(), ExternalRecordStatus.IMPORTED, job.duplicateDetected(),
            job.proposedPayload(), reviewNotes, reviewerId, Instant.now(),
            importedArchiveId, job.createdBy(), job.createdAt()
        ));
        repository.appendAuditLog(
            job.organizationId(), reviewerId, "IMPORT_APPROVED",
            "IMPORT_JOB", job.id(), Map.of("archiveRecordId", importedArchiveId.toString())
        );
        return approved;
    }

    @Transactional
    public SynchronizationJob synchronizeConnection(
        UUID userId,
        boolean platformAdmin,
        UUID connectionId,
        SyncMode syncMode
    ) {
        IntegrationConnection conn = connectionService.requireAuthorizedConnection(
            userId, platformAdmin, connectionId, "integration.harvest.execute"
        );
        List<ImportedRecordMapping> mappings = repository.findImportedMappingsByConnection(connectionId);
        List<SyncChange> changes = new ArrayList<>();
        int detected = 0;
        int conflicts = 0;
        int applied = 0;

        for (ImportedRecordMapping mapping : mappings) {
            ExternalMetadataRecord latestExt = repository.findExternalRecordById(mapping.externalMetadataRecordId()).orElse(null);
            ArchiveRecord internalRec = archiveRecordRepository.findById(mapping.archiveRecordId()).orElse(null);
            if (latestExt == null || internalRec == null) continue;

            String extTitle = stringOrNull(latestExt.normalizedMetadata().get("title"));
            String extDesc = stringOrNull(latestExt.normalizedMetadata().get("description"));

            if (extTitle != null && !extTitle.equals(internalRec.getTitle())) {
                detected++;
                boolean externallyManaged = mapping.externallyManagedFields().contains("title");
                if (externallyManaged) {
                    repository.updateImportedArchiveFields(internalRec.getId(), extTitle, null, userId);
                    applied++;
                    changes.add(new SyncChange(
                        UUID.randomUUID(), null, mapping.id(), "title",
                        internalRec.getTitle(), extTitle, false,
                        SyncResolutionStatus.APPLIED, userId, Instant.now()
                    ));
                } else {
                    // Never silently overwrite protected internally-authored EchoArchive fields
                    conflicts++;
                    changes.add(new SyncChange(
                        UUID.randomUUID(), null, mapping.id(), "title",
                        internalRec.getTitle(), extTitle, true,
                        SyncResolutionStatus.CONFLICT_PENDING_REVIEW, null, null
                    ));
                }
            }

            if (extDesc != null && !extDesc.equals(internalRec.getDescription())) {
                detected++;
                boolean externallyManaged = mapping.externallyManagedFields().contains("description");
                if (externallyManaged) {
                    repository.updateImportedArchiveFields(internalRec.getId(), null, extDesc, userId);
                    applied++;
                    changes.add(new SyncChange(
                        UUID.randomUUID(), null, mapping.id(), "description",
                        internalRec.getDescription(), extDesc, false,
                        SyncResolutionStatus.APPLIED, userId, Instant.now()
                    ));
                } else {
                    conflicts++;
                    changes.add(new SyncChange(
                        UUID.randomUUID(), null, mapping.id(), "description",
                        internalRec.getDescription(), extDesc, true,
                        SyncResolutionStatus.CONFLICT_PENDING_REVIEW, null, null
                    ));
                }
            }
        }

        SyncJobStatus jobStatus = conflicts > 0 ? SyncJobStatus.CONFLICTS_PENDING : SyncJobStatus.COMPLETED;
        SynchronizationJob saved = repository.saveSynchronizationJob(new SynchronizationJob(
            UUID.randomUUID(), connectionId, conn.organizationId(),
            syncMode != null ? syncMode : SyncMode.INCREMENTAL,
            jobStatus, detected, conflicts, applied, null, changes, Instant.now(), Instant.now(), userId
        ));
        repository.appendAuditLog(
            conn.organizationId(), userId, "SYNCHRONIZATION_EXECUTED",
            "SYNCHRONIZATION_JOB", saved.id(),
            Map.of("changesDetected", detected, "conflicts", conflicts, "applied", applied)
        );
        return saved;
    }

    @Transactional
    public SyncChange resolveConflict(UUID userId, boolean platformAdmin, UUID organizationId, UUID changeId, boolean acceptExternal) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "integration.import.review", platformAdmin);
        SyncChange existing = repository.findSyncChangeById(changeId)
            .orElseThrow(() -> new IllegalArgumentException("Synchronization conflict not found: " + changeId));
        SyncResolutionStatus target = acceptExternal
            ? SyncResolutionStatus.ACCEPTED_EXTERNAL : SyncResolutionStatus.KEPT_INTERNAL;
        return repository.updateSyncChangeResolution(changeId, target, userId);
    }

    public List<HarvestJob> listHarvestJobs(UUID userId, boolean platformAdmin, UUID connectionId) {
        connectionService.requireAuthorizedConnection(userId, platformAdmin, connectionId, "integration.harvest.read");
        return repository.findHarvestJobsByConnection(connectionId, 50);
    }

    public List<ExternalMetadataRecord> listExternalRecords(UUID userId, boolean platformAdmin, UUID connectionId) {
        connectionService.requireAuthorizedConnection(userId, platformAdmin, connectionId, "integration.harvest.read");
        return repository.findExternalRecordsByConnection(connectionId, 100);
    }

    public List<ImportJob> listImportJobs(UUID userId, boolean platformAdmin, UUID organizationId) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "integration.import.preview", platformAdmin);
        return repository.findImportJobsByOrganization(organizationId, 100);
    }

    public List<SynchronizationJob> listSyncJobs(UUID userId, boolean platformAdmin, UUID connectionId) {
        connectionService.requireAuthorizedConnection(userId, platformAdmin, connectionId, "integration.harvest.read");
        return repository.findSynchronizationJobsByConnection(connectionId, 30);
    }

    private UUID createDraftArchiveRecordFromExternal(UUID actorId, ImportJob job, ExternalMetadataRecord ext) {
        String title = String.valueOf(job.proposedPayload().getOrDefault("title", "External Archive Item"));
        String desc = stringOrNull(job.proposedPayload().get("description"));
        String creator = stringOrNull(job.proposedPayload().get("creator"));
        String langCode = String.valueOf(job.proposedPayload().getOrDefault("language", "en"));

        UUID langId = taxonomyRepository.findLanguageByCode(langCode)
            .or(() -> taxonomyRepository.findLanguageByCode("en"))
            .map(l -> l.getId())
            .orElse(UUID.randomUUID());

        UUID catId = taxonomyRepository.findCategoryByCode("MANUSCRIPT")
            .or(() -> taxonomyRepository.findAllActiveCategories().stream().findFirst())
            .map(c -> c.getId())
            .orElse(UUID.randomUUID());

        String slug = "ext-" + UUID.randomUUID().toString().substring(0, 8);
        ArchiveRecord draft = ArchiveRecord.builder()
            .id(UUID.randomUUID())
            .organizationId(job.organizationId())
            .collectionId(job.collectionId() != null ? job.collectionId() : job.organizationId())
            .title(title.length() > 290 ? title.substring(0, 290) : title)
            .slug(slug)
            .description(desc)
            .categoryId(catId)
            .primaryLanguageId(langId)
            .creator(creator)
            .contributorId(actorId)
            .visibility(ArchiveRecord.Visibility.ORGANIZATION)
            .status(ArchiveRecord.Status.DRAFT)
            .build();
        return archiveRecordService.createRecord(actorId, draft).getId();
    }

    private String stringOrNull(Object val) {
        return val != null ? String.valueOf(val) : null;
    }
}
