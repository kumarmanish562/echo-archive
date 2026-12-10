package com.echoarchive.interoperability.api;

import com.echoarchive.interoperability.api.dto.InteroperabilityDtos.*;
import com.echoarchive.interoperability.application.exporting.InteroperabilityExportAndRefService;
import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.ExportFormat;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;
import com.echoarchive.interoperability.domain.port.InteroperabilityAuthorizationPort;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/interoperability")
public class ExportAndExternalRefController {

    private final InteroperabilityExportAndRefService service;
    private final InteroperabilityAuthorizationPort authorizationPort;

    public ExportAndExternalRefController(
        InteroperabilityExportAndRefService service,
        InteroperabilityAuthorizationPort authorizationPort
    ) {
        this.service = service;
        this.authorizationPort = authorizationPort;
    }

    @PostMapping("/iiif/manifests/validate")
    public ResponseEntity<IiifManifestRecord> validateIiifManifest(
        @CurrentUser UUID userId, Authentication auth, @Valid @RequestBody ValidateIiifRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.validateAndStoreIiifManifest(
            userId, authorizationPort.isPlatformAdmin(auth), req.organizationId(),
            req.connectionId(), req.manifestUrl(), req.allowLocalMock()
        ));
    }

    @GetMapping("/iiif/manifests")
    public ResponseEntity<List<IiifManifestRecord>> listIiifManifests(
        @CurrentUser UUID userId, Authentication auth, @RequestParam UUID organizationId
    ) {
        return ResponseEntity.ok(service.listIiifManifests(userId, authorizationPort.isPlatformAdmin(auth), organizationId));
    }

    @PostMapping("/external-references")
    public ResponseEntity<ExternalReference> createExternalReference(
        @CurrentUser UUID userId, Authentication auth, @Valid @RequestBody CreateExternalReferenceRequest req
    ) {
        ExternalReference input = new ExternalReference(
            null, req.organizationId(), req.archiveRecordId(), req.sourceInstitution(),
            req.externalIdentifier(), req.sourceUrl(), req.referenceType(),
            req.attribution(), req.rightsStatement(), req.accessStatus(), userId, Instant.now()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.createExternalReference(userId, authorizationPort.isPlatformAdmin(auth), input));
    }

    @GetMapping("/external-references")
    public ResponseEntity<List<ExternalReference>> listExternalReferences(
        @CurrentUser UUID userId, Authentication auth, @RequestParam UUID organizationId
    ) {
        return ResponseEntity.ok(service.listExternalReferences(userId, authorizationPort.isPlatformAdmin(auth), organizationId));
    }

    @DeleteMapping("/external-references/{id}")
    public ResponseEntity<Void> deleteExternalReference(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID id
    ) {
        service.deleteExternalReference(userId, authorizationPort.isPlatformAdmin(auth), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/exports")
    public ResponseEntity<ExportJob> createExport(
        @CurrentUser UUID userId, Authentication auth, @Valid @RequestBody CreateExportRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createExport(
            userId, authorizationPort.isPlatformAdmin(auth), req.organizationId(),
            req.collectionId(), req.format(), req.publicOnly()
        ));
    }

    @GetMapping("/exports")
    public ResponseEntity<List<ExportJob>> listExports(
        @CurrentUser UUID userId, Authentication auth, @RequestParam UUID organizationId
    ) {
        return ResponseEntity.ok(service.listExports(userId, authorizationPort.isPlatformAdmin(auth), organizationId));
    }

    @GetMapping("/exports/{exportId}/download")
    public ResponseEntity<String> downloadExport(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID exportId
    ) {
        ExportJob job = service.downloadExport(userId, authorizationPort.isPlatformAdmin(auth), exportId);
        MediaType mediaType = switch (job.format()) {
            case DUBLIN_CORE_XML -> MediaType.APPLICATION_XML;
            case CSV -> MediaType.parseMediaType("text/csv");
            case JSON, JSON_LD -> MediaType.APPLICATION_JSON;
        };
        String ext = job.format() == ExportFormat.DUBLIN_CORE_XML ? "xml"
            : (job.format() == ExportFormat.CSV ? "csv" : "json");
        return ResponseEntity.ok()
            .contentType(mediaType)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"echoarchive-export-" + exportId + "." + ext + "\"")
            .body(job.contentPayload());
    }

    @PostMapping("/api-keys")
    public ResponseEntity<IssuedApiKey> issueApiKey(
        @CurrentUser UUID userId, Authentication auth, @Valid @RequestBody IssueApiKeyRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.issueApiKey(
            userId, authorizationPort.isPlatformAdmin(auth), req.organizationId(), req.keyName(), req.scopes()
        ));
    }

    @GetMapping("/api-keys")
    public ResponseEntity<List<IntegrationApiKey>> listApiKeys(
        @CurrentUser UUID userId, Authentication auth, @RequestParam UUID organizationId
    ) {
        return ResponseEntity.ok(service.listApiKeys(userId, authorizationPort.isPlatformAdmin(auth), organizationId));
    }

    @DeleteMapping("/api-keys/{keyId}")
    public ResponseEntity<Void> revokeApiKey(
        @CurrentUser UUID userId, Authentication auth, @RequestParam UUID organizationId, @PathVariable UUID keyId
    ) {
        service.revokeApiKey(userId, authorizationPort.isPlatformAdmin(auth), organizationId, keyId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<List<IntegrationAuditEntry>> listAuditLogs(
        @CurrentUser UUID userId, Authentication auth, @RequestParam UUID organizationId
    ) {
        return ResponseEntity.ok(service.listAuditLogs(userId, authorizationPort.isPlatformAdmin(auth), organizationId));
    }
}
