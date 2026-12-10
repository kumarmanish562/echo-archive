package com.echoarchive.interoperability.api;

import com.echoarchive.interoperability.api.dto.InteroperabilityDtos.*;
import com.echoarchive.interoperability.application.exporting.InteroperabilityExportAndRefService;
import com.echoarchive.interoperability.application.harvesting.HarvestImportAndSyncService;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;
import com.echoarchive.interoperability.domain.port.InteroperabilityAuthorizationPort;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/interoperability")
public class HarvestAndImportController {

    private final HarvestImportAndSyncService service;
    private final InteroperabilityExportAndRefService exportRefService;
    private final InteroperabilityAuthorizationPort authorizationPort;

    public HarvestAndImportController(
        HarvestImportAndSyncService service,
        InteroperabilityExportAndRefService exportRefService,
        InteroperabilityAuthorizationPort authorizationPort
    ) {
        this.service = service;
        this.exportRefService = exportRefService;
        this.authorizationPort = authorizationPort;
    }

    @PostMapping("/integrations/{connectionId}/harvest")
    public ResponseEntity<HarvestJob> startHarvest(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID connectionId,
        @RequestBody(required = false) ExecuteHarvestRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        ExecuteHarvestRequest safeReq = req != null ? req : new ExecuteHarvestRequest(null, null, null, null, null);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.executeHarvest(
            userId, admin, connectionId, safeReq.setSpec(), safeReq.metadataPrefix(),
            safeReq.fromDate(), safeReq.untilDate(), safeReq.mappingProfileId()
        ));
    }

    @GetMapping("/integrations/{connectionId}/harvest-history")
    public ResponseEntity<List<HarvestJob>> listHarvestHistory(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID connectionId
    ) {
        return ResponseEntity.ok(service.listHarvestJobs(userId, authorizationPort.isPlatformAdmin(auth), connectionId));
    }

    @PostMapping("/harvest-jobs/{jobId}/retry")
    public ResponseEntity<HarvestJob> retryHarvestJob(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID jobId,
        @RequestParam(required = false) UUID mappingProfileId
    ) {
        return ResponseEntity.ok(service.retryHarvestJob(userId, authorizationPort.isPlatformAdmin(auth), jobId, mappingProfileId));
    }

    @GetMapping("/integrations/{connectionId}/external-records")
    public ResponseEntity<List<ExternalMetadataRecord>> listExternalRecords(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID connectionId
    ) {
        return ResponseEntity.ok(service.listExternalRecords(userId, authorizationPort.isPlatformAdmin(auth), connectionId));
    }

    @GetMapping("/imports/preview/{externalRecordId}")
    public ResponseEntity<ImportPreview> previewImport(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID externalRecordId
    ) {
        return ResponseEntity.ok(service.previewImport(userId, authorizationPort.isPlatformAdmin(auth), externalRecordId));
    }

    @PostMapping("/imports")
    public ResponseEntity<ImportJob> queueImport(
        @CurrentUser UUID userId, Authentication auth, @Valid @RequestBody QueueImportRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.queueImportForReview(
            userId, authorizationPort.isPlatformAdmin(auth), req.externalRecordId(), req.collectionId(), req.mappingProfileId()
        ));
    }

    @GetMapping("/imports")
    public ResponseEntity<List<ImportJob>> listImports(
        @CurrentUser UUID userId, Authentication auth, @RequestParam UUID organizationId
    ) {
        return ResponseEntity.ok(service.listImportJobs(userId, authorizationPort.isPlatformAdmin(auth), organizationId));
    }

    @PostMapping("/imports/{importId}/review")
    public ResponseEntity<ImportJob> reviewImport(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID importId,
        @Valid @RequestBody ReviewImportRequest req
    ) {
        return ResponseEntity.ok(service.reviewImport(
            userId, authorizationPort.isPlatformAdmin(auth), importId, req.approve(), req.reviewNotes()
        ));
    }

    @PostMapping("/integrations/{connectionId}/synchronize")
    public ResponseEntity<SynchronizationJob> synchronize(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID connectionId,
        @RequestBody(required = false) RunSyncRequest req
    ) {
        return ResponseEntity.ok(service.synchronizeConnection(
            userId, authorizationPort.isPlatformAdmin(auth), connectionId, req != null ? req.syncMode() : null
        ));
    }

    @GetMapping("/integrations/{connectionId}/synchronizations")
    public ResponseEntity<List<SynchronizationJob>> listSyncJobs(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID connectionId
    ) {
        return ResponseEntity.ok(service.listSyncJobs(userId, authorizationPort.isPlatformAdmin(auth), connectionId));
    }

    @PostMapping("/synchronizations/changes/{changeId}/resolve")
    public ResponseEntity<SyncChange> resolveSyncConflict(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID changeId,
        @Valid @RequestBody ResolveSyncConflictRequest req
    ) {
        return ResponseEntity.ok(service.resolveConflict(
            userId, authorizationPort.isPlatformAdmin(auth), req.organizationId(), changeId, req.acceptExternal()
        ));
    }

    @PostMapping("/mappings")
    public ResponseEntity<MetadataMappingProfile> createMappingProfile(
        @CurrentUser UUID userId, Authentication auth, @Valid @RequestBody CreateMappingProfileRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(exportRefService.createMappingProfile(
            userId, authorizationPort.isPlatformAdmin(auth), req.organizationId(),
            req.institutionId(), req.profileName(), req.sourceFormat(), req.rules()
        ));
    }

    @GetMapping("/mappings")
    public ResponseEntity<List<MetadataMappingProfile>> listMappingProfiles(
        @CurrentUser UUID userId, Authentication auth, @RequestParam UUID organizationId
    ) {
        return ResponseEntity.ok(exportRefService.listMappingProfiles(userId, authorizationPort.isPlatformAdmin(auth), organizationId));
    }
}
