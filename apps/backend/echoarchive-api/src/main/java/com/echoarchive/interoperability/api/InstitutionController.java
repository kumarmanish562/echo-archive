package com.echoarchive.interoperability.api;

import com.echoarchive.interoperability.api.dto.InteroperabilityDtos.*;
import com.echoarchive.interoperability.application.connection.InstitutionAndConnectionService;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;
import com.echoarchive.interoperability.domain.port.InteroperabilityAuthorizationPort;
import com.echoarchive.interoperability.domain.port.InteroperabilityRepository;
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
@RequestMapping("/api/v1/interoperability/institutions")
public class InstitutionController {

    private final InstitutionAndConnectionService service;
    private final InteroperabilityRepository repository;
    private final InteroperabilityAuthorizationPort authorizationPort;

    public InstitutionController(
        InstitutionAndConnectionService service,
        InteroperabilityRepository repository,
        InteroperabilityAuthorizationPort authorizationPort
    ) {
        this.service = service;
        this.repository = repository;
        this.authorizationPort = authorizationPort;
    }

    @PostMapping
    public ResponseEntity<Institution> createInstitution(
        @CurrentUser UUID userId, Authentication auth, @Valid @RequestBody CreateInstitutionRequest req
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(auth);
        Institution input = new Institution(
            null, req.organizationId(), req.name(), req.institutionType(), req.description(),
            req.website(), req.country(), req.locationSummary(), req.contactEmail(),
            req.externalIdentifier(), req.publicVisible(), userId, Instant.now(), Instant.now()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createInstitution(userId, admin, input));
    }

    @GetMapping
    public ResponseEntity<List<Institution>> listInstitutions(@CurrentUser UUID userId, Authentication auth) {
        return ResponseEntity.ok(service.listInstitutions(userId, authorizationPort.isPlatformAdmin(auth)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Institution> getInstitution(@CurrentUser UUID userId, Authentication auth, @PathVariable UUID id) {
        return ResponseEntity.ok(service.getInstitution(userId, authorizationPort.isPlatformAdmin(auth), id));
    }

    @GetMapping("/{id}/members")
    public ResponseEntity<List<InstitutionMember>> listMembers(@CurrentUser UUID userId, Authentication auth, @PathVariable UUID id) {
        Institution inst = service.getInstitution(userId, authorizationPort.isPlatformAdmin(auth), id);
        return ResponseEntity.ok(repository.findInstitutionMembers(inst.id()));
    }

    @PostMapping("/{id}/members")
    public ResponseEntity<InstitutionMember> assignMember(
        @CurrentUser UUID userId, Authentication auth, @PathVariable UUID id,
        @Valid @RequestBody AssignInstitutionMemberRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.addMember(userId, authorizationPort.isPlatformAdmin(auth), id, req.userId(), req.roleCode()));
    }
}
