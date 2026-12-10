package com.echoarchive.interoperability.api;

import com.echoarchive.interoperability.api.dto.InteroperabilityDtos.*;
import com.echoarchive.interoperability.application.connection.InstitutionAndConnectionService;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;
import com.echoarchive.interoperability.domain.port.InteroperabilityAuthorizationPort;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/interoperability/integrations")
public class IntegrationController {

    private final InstitutionAndConnectionService service;
    private final InteroperabilityAuthorizationPort authorizationPort;

    public IntegrationController(
        InstitutionAndConnectionService service,
        InteroperabilityAuthorizationPort authorizationPort
    ) {
        this.service = service;
        this.authorizationPort = authorizationPort;
    }

    @PostMapping
    public ResponseEntity<IntegrationConnection> registerConnection(
        @CurrentUser UUID userId, Authentication auth, @Valid @RequestBody RegisterConnectionRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        IntegrationConnection input = new IntegrationConnection(
            null, req.institutionId(), req.organizationId(), req.connectionName(),
            req.protocol(), req.baseUrl(), req.authenticationType(),
            null, false, req.metadataFormat(), req.defaultLanguage(),
            true, req.allowLocalMock(), req.syncFrequency(),
            null, null, null, userId, Instant.now(), Instant.now()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.registerConnection(userId, admin, input, req.credentialSecret()));
    }

    @GetMapping
    public ResponseEntity<List<IntegrationConnection>> listConnections(
        @CurrentUser UUID userId, Authentication auth, @RequestParam(required = false) UUID organizationId
    ) {
        return ResponseEntity.ok(service.listConnections(userId, authorizationPort.isPlatformAdmin(auth), organizationId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<IntegrationConnection> getConnection(@CurrentUser UUID userId, Authentication auth, @PathVariable UUID id) {
        return ResponseEntity.ok(service.requireAuthorizedConnection(
            userId, authorizationPort.isPlatformAdmin(auth), id, "integration.organization.read"
        ));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> disableConnection(@CurrentUser UUID userId, Authentication auth, @PathVariable UUID id) {
        service.disableConnection(userId, authorizationPort.isPlatformAdmin(auth), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/credentials/rotate")
    public ResponseEntity<Void> rotateCredential(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID id,
        @Valid @RequestBody RotateCredentialRequest req
    ) {
        service.rotateCredential(userId, authorizationPort.isPlatformAdmin(auth), id, req.newSecret());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/test")
    public ResponseEntity<ConnectionTestResult> testConnection(@CurrentUser UUID userId, Authentication auth, @PathVariable UUID id) {
        return ResponseEntity.ok(service.testConnection(userId, authorizationPort.isPlatformAdmin(auth), id));
    }

    @GetMapping("/{id}/capabilities")
    public ResponseEntity<RepositoryCapabilities> discoverCapabilities(@CurrentUser UUID userId, Authentication auth, @PathVariable UUID id) {
        return ResponseEntity.ok(service.discoverCapabilities(userId, authorizationPort.isPlatformAdmin(auth), id));
    }
}
