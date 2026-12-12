package com.echoarchive.governance.application;

import com.echoarchive.audit.domain.model.AuditLog;
import com.echoarchive.audit.domain.repository.AuditLogRepository;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceCachePort;
import com.echoarchive.governance.domain.model.GovernanceModels.*;
import com.echoarchive.governance.domain.port.GovernanceRepository;
import com.echoarchive.governance.domain.port.ResourceAuthorizationService;
import com.echoarchive.interoperability.domain.port.InteroperabilityAuthorizationPort;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Manages independent cultural rights, consent traceability/revocation,
 * human-only cultural restriction governance, and synchronized search/cache invalidation.
 */
@Service
public class CulturalGovernanceService {

    private final GovernanceRepository repository;
    private final InteroperabilityAuthorizationPort authorizationPort;
    private final ResourceAuthorizationService resourceAuth;
    private final AuditLogRepository auditLogRepository;
    private final DiscoveryIntelligenceCachePort discoveryCache;

    public CulturalGovernanceService(
        GovernanceRepository repository,
        InteroperabilityAuthorizationPort authorizationPort,
        ResourceAuthorizationService resourceAuth,
        AuditLogRepository auditLogRepository,
        ObjectProvider<DiscoveryIntelligenceCachePort> discoveryCacheProvider
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.resourceAuth = resourceAuth;
        this.auditLogRepository = auditLogRepository;
        this.discoveryCache = discoveryCacheProvider != null ? discoveryCacheProvider.getIfAvailable() : null;
    }

    @Transactional
    public CulturalRightsPolicy upsertRightsPolicy(UUID actorId, boolean platformAdmin, CulturalRightsPolicy policy) {
        authorizationPort.assertOrganizationPermission(actorId, policy.organizationId(), "governance.rights.manage", platformAdmin);
        CulturalRightsPolicy saved = repository.saveCulturalRightsPolicy(new CulturalRightsPolicy(
            policy.archiveRecordId(),
            policy.organizationId(),
            policy.recordVisibility(),
            policy.mediaViewAllowed(),
            policy.mediaDownloadAllowed(),
            policy.mediaReproduceAllowed(),
            policy.translateAllowed(),
            policy.aiIndexAllowed(),
            policy.aiProcessAllowed(),
            policy.preciseLocationAllowed(),
            policy.exportAllowed(),
            policy.commercialUseAllowed(),
            policy.policyVersion(),
            actorId,
            Instant.now()
        ));

        boolean restrictedVis = "RESTRICTED".equalsIgnoreCase(policy.recordVisibility());
        repository.applySearchAndAiRestriction(
            policy.archiveRecordId(),
            policy.organizationId(),
            !policy.aiIndexAllowed(),
            restrictedVis,
            restrictedVis ? "SACRED_RESTRICTED" : "STANDARD",
            actorId
        );
        invalidateDiscoveryCaches();
        recordAudit(actorId, policy.organizationId(), "CULTURAL_RIGHTS_UPDATED", "ARCHIVE_RECORD", policy.archiveRecordId(),
            Map.of("aiIndexAllowed", policy.aiIndexAllowed(), "visibility", policy.recordVisibility()));
        return saved;
    }

    public CulturalRightsPolicy getRightsPolicy(UUID userId, boolean platformAdmin, UUID recordId) {
        if (!resourceAuth.canReadRecord(userId, platformAdmin, recordId)) {
            throw new AccessDeniedException("Not authorized to inspect rights for archive record " + recordId);
        }
        return repository.findCulturalRightsPolicy(recordId)
            .orElseThrow(() -> new IllegalArgumentException("Cultural rights policy not found for record: " + recordId));
    }

    @Transactional
    public ConsentRecord recordConsent(UUID actorId, boolean platformAdmin, ConsentRecord input) {
        authorizationPort.assertOrganizationPermission(actorId, input.organizationId(), "governance.consent.manage", platformAdmin);
        ConsentRecord saved = repository.saveConsentRecord(new ConsentRecord(
            UUID.randomUUID(),
            input.organizationId(),
            input.archiveRecordId(),
            input.mediaAssetId(),
            input.subjectName(),
            input.representativeName(),
            input.purpose(),
            input.scope(),
            input.authorizedUsages() != null ? input.authorizedUsages() : List.of(),
            input.evidenceReference(),
            input.consentDate() != null ? input.consentDate() : Instant.now(),
            input.expiresAt(),
            null,
            null,
            ConsentStatus.ACTIVE,
            actorId,
            Instant.now()
        ));
        recordAudit(actorId, input.organizationId(), "CONSENT_RECORDED", "CONSENT_RECORD", saved.id(),
            Map.of("purpose", saved.purpose()));
        return saved;
    }

    @Transactional
    public ConsentRecord revokeConsent(UUID actorId, boolean platformAdmin, UUID consentId, String reason) {
        ConsentRecord existing = repository.findConsentRecordById(consentId)
            .orElseThrow(() -> new IllegalArgumentException("Consent record not found: " + consentId));
        authorizationPort.assertOrganizationPermission(actorId, existing.organizationId(), "governance.consent.manage", platformAdmin);
        ConsentRecord revoked = repository.revokeConsent(consentId, reason);

        if (existing.archiveRecordId() != null) {
            repository.applySearchAndAiRestriction(
                existing.archiveRecordId(), existing.organizationId(), true, false, "COMMUNITY_ONLY", actorId
            );
            invalidateDiscoveryCaches();
        }
        recordAudit(actorId, existing.organizationId(), "CONSENT_REVOKED", "CONSENT_RECORD", consentId,
            Map.of("reason", reason != null ? reason : "Revoked"));
        return revoked;
    }

    @Transactional
    public CulturalRestrictionRequest submitRestrictionRequest(
        UUID userId, boolean platformAdmin, UUID organizationId, UUID archiveRecordId, String concernSummary, RestrictionLevel level
    ) {
        authorizationPort.assertUserActive(userId);
        if (!resourceAuth.canReadRecord(userId, platformAdmin, archiveRecordId)) {
            throw new AccessDeniedException("Not authorized to reference record: " + archiveRecordId);
        }
        CulturalRestrictionRequest saved = repository.saveRestrictionRequest(new CulturalRestrictionRequest(
            UUID.randomUUID(), organizationId, archiveRecordId, userId, concernSummary, level,
            RestrictionRequestStatus.SUBMITTED, null, null, null, Instant.now()
        ));
        recordAudit(userId, organizationId, "RESTRICTION_REQUEST_SUBMITTED", "ARCHIVE_RECORD", archiveRecordId,
            Map.of("level", level.name()));
        return saved;
    }

    @Transactional
    public CulturalRestrictionRequest reviewRestrictionRequest(
        UUID reviewerId, boolean platformAdmin, UUID requestId, boolean approve, String rationale
    ) {
        CulturalRestrictionRequest existing = repository.findRestrictionRequestById(requestId)
            .orElseThrow(() -> new IllegalArgumentException("Restriction request not found: " + requestId));
        authorizationPort.assertOrganizationPermission(reviewerId, existing.organizationId(), "governance.restriction.review", platformAdmin);

        RestrictionRequestStatus targetStatus = approve ? RestrictionRequestStatus.APPROVED : RestrictionRequestStatus.REJECTED;
        CulturalRestrictionRequest updated = repository.updateRestrictionDecision(requestId, targetStatus, reviewerId, rationale);

        if (approve) {
            boolean hidePublic = existing.requestedRestrictionLevel() == RestrictionLevel.SACRED_RESTRICTED
                || existing.requestedRestrictionLevel() == RestrictionLevel.COMMUNITY_ONLY;
            boolean disableAi = hidePublic || existing.requestedRestrictionLevel() == RestrictionLevel.DISABLE_AI_PROCESSING;
            String sensitivity = existing.requestedRestrictionLevel() == RestrictionLevel.SACRED_RESTRICTED
                ? "SACRED_RESTRICTED" : "COMMUNITY_ONLY";

            repository.applySearchAndAiRestriction(
                existing.archiveRecordId(), existing.organizationId(), disableAi, hidePublic, sensitivity, reviewerId
            );
            var existingPolicy = repository.findCulturalRightsPolicy(existing.archiveRecordId()).orElse(null);
            repository.saveCulturalRightsPolicy(new CulturalRightsPolicy(
                existing.archiveRecordId(),
                existing.organizationId(),
                hidePublic ? "RESTRICTED" : (existingPolicy != null ? existingPolicy.recordVisibility() : "ORGANIZATION"),
                existingPolicy == null || existingPolicy.mediaViewAllowed(),
                !hidePublic && existingPolicy != null && existingPolicy.mediaDownloadAllowed(),
                !hidePublic && existingPolicy != null && existingPolicy.mediaReproduceAllowed(),
                existingPolicy != null && existingPolicy.translateAllowed(),
                !disableAi && (existingPolicy == null || existingPolicy.aiIndexAllowed()),
                !disableAi && (existingPolicy == null || existingPolicy.aiProcessAllowed()),
                existing.requestedRestrictionLevel() != RestrictionLevel.HIDE_PRECISE_LOCATION && !hidePublic,
                existing.requestedRestrictionLevel() != RestrictionLevel.REVOKE_PUBLIC_EXPORT && !hidePublic,
                false,
                existingPolicy != null ? existingPolicy.policyVersion() + 1 : 1,
                reviewerId,
                Instant.now()
            ));
            invalidateDiscoveryCaches();
        }
        recordAudit(reviewerId, existing.organizationId(), "RESTRICTION_REQUEST_REVIEWED", "ARCHIVE_RECORD", existing.archiveRecordId(),
            Map.of("approved", approve, "level", existing.requestedRestrictionLevel().name()));
        return updated;
    }

    public List<ConsentRecord> listConsents(UUID userId, boolean platformAdmin, UUID organizationId) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "governance.consent.manage", platformAdmin);
        return repository.findConsentsByOrganization(organizationId);
    }

    public List<CulturalRestrictionRequest> listRestrictionRequests(UUID userId, boolean platformAdmin, UUID organizationId) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "governance.restriction.review", platformAdmin);
        return repository.findRestrictionRequestsByOrganization(organizationId);
    }

    public List<DataClassificationPolicy> listDataClassifications(UUID userId, boolean platformAdmin, UUID organizationId) {
        authorizationPort.assertOrganizationPermission(userId, organizationId, "governance.security.audit", platformAdmin);
        return repository.findAllDataClassifications();
    }

    private void invalidateDiscoveryCaches() {
        if (discoveryCache != null) {
            discoveryCache.invalidatePrefix("rec:");
        }
    }

    private void recordAudit(UUID actorId, UUID orgId, String action, String resourceType, UUID resourceId, Map<String, Object> metadata) {
        auditLogRepository.save(AuditLog.builder()
            .id(UUID.randomUUID())
            .actorUserId(actorId)
            .organizationId(orgId)
            .action(action)
            .resourceType(resourceType)
            .resourceId(resourceId)
            .metadata(metadata)
            .createdAt(Instant.now())
            .build());
    }
}
