package com.echoarchive.interoperability.application.connection;

import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.*;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;
import com.echoarchive.interoperability.domain.port.InteroperabilityAuthorizationPort;
import com.echoarchive.interoperability.domain.port.InteroperabilityRepository;
import com.echoarchive.interoperability.domain.port.RepositoryAdapter;
import com.echoarchive.interoperability.infrastructure.iiif.IiifRepositoryAdapter;
import com.echoarchive.interoperability.infrastructure.oai.OaiPmhRepositoryAdapter;
import com.echoarchive.interoperability.infrastructure.rest.RestJsonLdRepositoryAdapter;
import com.echoarchive.interoperability.infrastructure.security.AesCredentialCipher;
import com.echoarchive.interoperability.infrastructure.security.SsrfProtectedHttpClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Manages institutional profiles, member roles, encrypted repository connections,
 * SSRF validation, credential rotation, and connectivity discovery.
 */
@Service
public class InstitutionAndConnectionService {

    private final InteroperabilityRepository repository;
    private final InteroperabilityAuthorizationPort authorizationPort;
    private final SsrfProtectedHttpClient httpClient;
    private final AesCredentialCipher cipher;
    private final OaiPmhRepositoryAdapter oaiAdapter;
    private final IiifRepositoryAdapter iiifAdapter;
    private final RestJsonLdRepositoryAdapter restJsonLdAdapter;

    public InstitutionAndConnectionService(
        InteroperabilityRepository repository,
        InteroperabilityAuthorizationPort authorizationPort,
        SsrfProtectedHttpClient httpClient,
        AesCredentialCipher cipher,
        OaiPmhRepositoryAdapter oaiAdapter,
        IiifRepositoryAdapter iiifAdapter,
        RestJsonLdRepositoryAdapter restJsonLdAdapter
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.httpClient = httpClient;
        this.cipher = cipher;
        this.oaiAdapter = oaiAdapter;
        this.iiifAdapter = iiifAdapter;
        this.restJsonLdAdapter = restJsonLdAdapter;
    }

    @Transactional
    public Institution createInstitution(UUID userId, boolean platformAdmin, Institution input) {
        authorizationPort.assertOrganizationPermission(userId, input.organizationId(), "integration.organization.manage", platformAdmin);
        Instant now = Instant.now();
        Institution saved = repository.saveInstitution(new Institution(
            UUID.randomUUID(), input.organizationId(), input.name().trim(),
            input.institutionType(), input.description(), input.website(),
            input.country(), input.locationSummary(), input.contactEmail(),
            input.externalIdentifier(), input.publicVisible(), userId, now, now
        ));
        repository.appendAuditLog(
            input.organizationId(), userId, "INSTITUTION_REGISTERED",
            "INSTITUTION", saved.id(), Map.of("name", saved.name(), "type", saved.institutionType().name())
        );
        return saved;
    }

    public List<Institution> listInstitutions(UUID userId, boolean platformAdmin) {
        authorizationPort.assertUserActive(userId);
        return repository.findInstitutionsForUser(userId, platformAdmin);
    }

    public Institution getInstitution(UUID userId, boolean platformAdmin, UUID institutionId) {
        Institution inst = repository.findInstitutionById(institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Institution not found: " + institutionId));
        if (!inst.publicVisible()) {
            authorizationPort.assertOrganizationPermission(userId, inst.organizationId(), "integration.organization.read", platformAdmin);
        } else {
            authorizationPort.assertUserActive(userId);
        }
        return inst;
    }

    @Transactional
    public InstitutionMember addMember(UUID actorId, boolean platformAdmin, UUID institutionId, UUID memberUserId, String roleCode) {
        Institution inst = repository.findInstitutionById(institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Institution not found: " + institutionId));
        authorizationPort.assertOrganizationPermission(actorId, inst.organizationId(), "integration.organization.manage", platformAdmin);
        InstitutionMember saved = repository.saveInstitutionMember(
            new InstitutionMember(UUID.randomUUID(), institutionId, memberUserId, roleCode, true, Instant.now())
        );
        repository.appendAuditLog(
            inst.organizationId(), actorId, "INSTITUTION_MEMBER_ASSIGNED",
            "INSTITUTION", institutionId, Map.of("memberUserId", memberUserId.toString(), "roleCode", roleCode)
        );
        return saved;
    }

    @Transactional
    public IntegrationConnection registerConnection(
        UUID userId,
        boolean platformAdmin,
        IntegrationConnection input,
        String rawCredentialSecret
    ) {
        authorizationPort.assertOrganizationPermission(userId, input.organizationId(), "integration.connection.create", platformAdmin);
        Institution inst = repository.findInstitutionById(input.institutionId())
            .orElseThrow(() -> new IllegalArgumentException("Institution not found: " + input.institutionId()));
        if (!inst.organizationId().equals(input.organizationId())) {
            throw new org.springframework.security.access.AccessDeniedException("Institution does not belong to target organization");
        }

        // Enforce SSRF validation before saving external URL
        httpClient.validateAndResolveUrl(input.baseUrl(), input.allowLocalMock());

        UUID connId = UUID.randomUUID();
        Instant now = Instant.now();
        boolean hasSecret = rawCredentialSecret != null && !rawCredentialSecret.isBlank();

        IntegrationConnection saved = repository.saveConnection(new IntegrationConnection(
            connId, input.institutionId(), input.organizationId(), input.connectionName().trim(),
            input.protocol(), input.baseUrl().trim(),
            input.authenticationType() != null ? input.authenticationType() : AuthenticationType.NONE,
            hasSecret ? "vault://encrypted/v1" : null,
            hasSecret,
            input.metadataFormat() != null ? input.metadataFormat() : "oai_dc",
            input.defaultLanguage() != null ? input.defaultLanguage() : "en",
            true,
            input.allowLocalMock(),
            input.syncFrequency() != null ? input.syncFrequency() : SyncFrequency.MANUAL,
            ConnectionHealthStatus.UNKNOWN,
            null,
            null,
            userId,
            now,
            now
        ));

        if (hasSecret) {
            var enc = cipher.encrypt(rawCredentialSecret);
            repository.saveEncryptedCredential(new EncryptedCredential(
                UUID.randomUUID(), connId, 1, saved.authenticationType(),
                enc.encryptedBase64(), enc.ivBase64(), true, null, userId, now
            ));
        }

        repository.appendAuditLog(
            saved.organizationId(), userId, "CONNECTION_REGISTERED",
            "INTEGRATION_CONNECTION", saved.id(),
            Map.of("protocol", saved.protocol().name(), "connectionName", saved.connectionName())
        );
        return saved;
    }

    @Transactional
    public void rotateCredential(UUID userId, boolean platformAdmin, UUID connectionId, String newSecret) {
        IntegrationConnection conn = requireAuthorizedConnection(userId, platformAdmin, connectionId, "integration.connection.update");
        var enc = cipher.encrypt(newSecret);
        repository.saveEncryptedCredential(new EncryptedCredential(
            UUID.randomUUID(), connectionId, 2, conn.authenticationType(),
            enc.encryptedBase64(), enc.ivBase64(), true, Instant.now(), userId, Instant.now()
        ));
        repository.appendAuditLog(
            conn.organizationId(), userId, "CONNECTION_CREDENTIAL_ROTATED",
            "INTEGRATION_CONNECTION", connectionId, Map.of("rotated", true)
        );
    }

    public List<IntegrationConnection> listConnections(UUID userId, boolean platformAdmin, UUID organizationId) {
        authorizationPort.assertUserActive(userId);
        if (organizationId != null) {
            authorizationPort.assertOrganizationPermission(userId, organizationId, "integration.organization.read", platformAdmin);
            return repository.findConnectionsForOrganization(organizationId);
        }
        return repository.findAllConnectionsForUser(userId, platformAdmin);
    }

    @Transactional
    public void disableConnection(UUID userId, boolean platformAdmin, UUID connectionId) {
        IntegrationConnection conn = requireAuthorizedConnection(userId, platformAdmin, connectionId, "integration.connection.delete");
        repository.deleteOrDisableConnection(connectionId);
        repository.appendAuditLog(
            conn.organizationId(), userId, "CONNECTION_DISABLED",
            "INTEGRATION_CONNECTION", connectionId, Map.of()
        );
    }

    public ConnectionTestResult testConnection(UUID userId, boolean platformAdmin, UUID connectionId) {
        IntegrationConnection conn = requireAuthorizedConnection(userId, platformAdmin, connectionId, "integration.connection.test");
        String secret = decryptActiveSecret(connectionId);
        RepositoryAdapter adapter = resolveAdapter(conn.protocol());
        ConnectionTestResult result;
        try {
            result = adapter.testConnection(conn, secret);
        } catch (RuntimeException ex) {
            result = new ConnectionTestResult(
                conn.id(), false, ConnectionHealthStatus.UNHEALTHY,
                conn.connectionName(), conn.protocol().name(), 0L, ex.getMessage()
            );
        }
        repository.updateConnectionHealth(
            conn.id(),
            result.healthStatus(),
            result.reachable() ? null : result.message(),
            result.reachable() ? Instant.now() : null
        );
        repository.appendAuditLog(
            conn.organizationId(), userId, "CONNECTION_TESTED",
            "INTEGRATION_CONNECTION", conn.id(),
            Map.of("reachable", result.reachable(), "healthStatus", result.healthStatus().name())
        );
        return result;
    }

    public RepositoryCapabilities discoverCapabilities(UUID userId, boolean platformAdmin, UUID connectionId) {
        IntegrationConnection conn = requireAuthorizedConnection(userId, platformAdmin, connectionId, "integration.connection.test");
        return resolveAdapter(conn.protocol()).discoverCapabilities(conn, decryptActiveSecret(connectionId));
    }

    public IntegrationConnection requireAuthorizedConnection(UUID userId, boolean platformAdmin, UUID connectionId, String permission) {
        IntegrationConnection conn = repository.findConnectionById(connectionId)
            .orElseThrow(() -> new IllegalArgumentException("Integration connection not found: " + connectionId));
        authorizationPort.assertOrganizationPermission(userId, conn.organizationId(), permission, platformAdmin);
        return conn;
    }

    public String decryptActiveSecret(UUID connectionId) {
        return repository.findActiveCredentialForConnection(connectionId)
            .map(c -> cipher.decrypt(c.encryptedSecret(), c.ivBase64()))
            .orElse(null);
    }

    public RepositoryAdapter resolveAdapter(RepositoryProtocol protocol) {
        if (protocol == RepositoryProtocol.OAI_PMH) return oaiAdapter;
        if (protocol == RepositoryProtocol.IIIF) return iiifAdapter;
        if (protocol == RepositoryProtocol.REST_API || protocol == RepositoryProtocol.JSON_LD) return restJsonLdAdapter;
        throw new IllegalArgumentException("Manual reference protocol does not execute remote adapter harvests");
    }
}
