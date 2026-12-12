package com.echoarchive.governance.infrastructure.security;

import com.echoarchive.archive.domain.model.ArchiveRecord;
import com.echoarchive.archive.domain.repository.ArchiveRecordRepository;
import com.echoarchive.collection.domain.repository.AccessControlRepository;
import com.echoarchive.governance.domain.model.GovernanceModels.*;
import com.echoarchive.governance.domain.port.GovernanceRepository;
import com.echoarchive.governance.domain.port.ResourceAuthorizationService;
import com.echoarchive.identity.domain.model.UserProfile;
import com.echoarchive.identity.domain.repository.UserProfileRepository;
import com.echoarchive.media.domain.repository.MediaAssetRepository;
import com.echoarchive.organization.domain.model.OrganizationMembership;
import com.echoarchive.organization.domain.repository.OrganizationMembershipRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Authoritative backend implementation of ResourceAuthorizationService.
 * Combines live tenant membership, collection ACLs, record visibility,
 * independent cultural rights policies, consent revocation, and geographic disclosure checks.
 */
@Service
public class LiveResourceAuthorizationService implements ResourceAuthorizationService {

    private final ArchiveRecordRepository archiveRecordRepository;
    private final AccessControlRepository accessControlRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final UserProfileRepository userProfileRepository;
    private final MediaAssetRepository mediaAssetRepository;
    private final GovernanceRepository governanceRepository;
    private final JdbcTemplate jdbcTemplate;

    public LiveResourceAuthorizationService(
        ArchiveRecordRepository archiveRecordRepository,
        AccessControlRepository accessControlRepository,
        OrganizationMembershipRepository membershipRepository,
        UserProfileRepository userProfileRepository,
        MediaAssetRepository mediaAssetRepository,
        GovernanceRepository governanceRepository,
        JdbcTemplate jdbcTemplate
    ) {
        this.archiveRecordRepository = archiveRecordRepository;
        this.accessControlRepository = accessControlRepository;
        this.membershipRepository = membershipRepository;
        this.userProfileRepository = userProfileRepository;
        this.mediaAssetRepository = mediaAssetRepository;
        this.governanceRepository = governanceRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean canReadRecord(UUID userId, boolean platformAdmin, UUID recordId) {
        if (recordId == null || isUserSuspendedOrDeactivated(userId)) {
            return false;
        }
        ArchiveRecord rec = archiveRecordRepository.findById(recordId).orElse(null);
        if (rec == null) {
            return false;
        }
        if (platformAdmin) {
            return true;
        }
        if (rec.getStatus() == ArchiveRecord.Status.REJECTED || rec.getStatus() == ArchiveRecord.Status.ARCHIVED) {
            return false;
        }
        if (rec.getVisibility() == ArchiveRecord.Visibility.PUBLIC && rec.getStatus() == ArchiveRecord.Status.PUBLISHED) {
            return true;
        }
        if (userId == null) {
            return false;
        }
        if (rec.getVisibility() == ArchiveRecord.Visibility.ORGANIZATION
            && isActiveOrgMember(userId, rec.getOrganizationId())) {
            return true;
        }
        return rec.getCollectionId() != null && accessControlRepository.canUserViewCollection(userId, rec.getCollectionId());
    }

    @Override
    public boolean canUpdateRecord(UUID userId, boolean platformAdmin, UUID recordId) {
        if (userId == null || recordId == null || isUserSuspendedOrDeactivated(userId)) {
            return false;
        }
        if (platformAdmin) {
            return archiveRecordRepository.findById(recordId).isPresent();
        }
        ArchiveRecord rec = archiveRecordRepository.findById(recordId).orElse(null);
        if (rec == null) {
            return false;
        }
        if (userId.equals(rec.getCreatedById()) && rec.getStatus() == ArchiveRecord.Status.DRAFT) {
            return isActiveOrgMember(userId, rec.getOrganizationId());
        }
        return hasOrgPermission(userId, rec.getOrganizationId(), "COLLECTION_REVIEW_RECORD")
            || (rec.getCollectionId() != null && accessControlRepository.canUserUpdateCollection(userId, rec.getCollectionId()));
    }

    @Override
    public boolean canDownloadAsset(UUID userId, boolean platformAdmin, UUID assetId) {
        if (assetId == null || isUserSuspendedOrDeactivated(userId)) {
            return false;
        }
        var assetOpt = mediaAssetRepository.findById(assetId);
        if (assetOpt.isEmpty()) {
            return false;
        }
        var asset = assetOpt.get();
        if (asset.getArchiveRecordId() == null) {
            return platformAdmin || (userId != null && isActiveOrgMember(userId, asset.getOrganizationId()));
        }
        // Public record visibility does NOT automatically grant media download permission
        return canReadRecord(userId, platformAdmin, asset.getArchiveRecordId())
            && hasRightForRecord(userId, platformAdmin, asset.getArchiveRecordId(), CulturalRight.MEDIA_DOWNLOAD);
    }

    @Override
    public boolean canUseForAiIndexing(UUID userId, boolean platformAdmin, UUID recordId) {
        if (!canReadRecord(userId, platformAdmin, recordId)) {
            return false;
        }
        return hasRightForRecord(userId, platformAdmin, recordId, CulturalRight.CONTENT_AI_INDEX);
    }

    @Override
    public boolean canViewPreciseLocation(UUID userId, boolean platformAdmin, UUID locationId) {
        if (locationId == null || isUserSuspendedOrDeactivated(userId)) {
            return false;
        }
        if (platformAdmin) {
            return true;
        }
        List<String> visibilities = jdbcTemplate.queryForList(
            "SELECT visibility FROM geographic_disclosure_policies WHERE location_id = ?",
            String.class,
            locationId
        );
        if (visibilities.isEmpty()) {
            // Default deny precise coordinates when no explicit public disclosure policy exists
            return false;
        }
        return "PUBLIC_EXACT".equals(visibilities.get(0));
    }

    @Override
    public boolean hasRightForRecord(UUID userId, boolean platformAdmin, UUID recordId, CulturalRight right) {
        if (recordId == null || isUserSuspendedOrDeactivated(userId)) {
            return false;
        }
        if (!canReadRecord(userId, platformAdmin, recordId)) {
            return false;
        }
        if (platformAdmin) {
            return true;
        }

        // Check active vs revoked consent records linked to this archive record
        List<ConsentRecord> consents = governanceRepository.findConsentsByRecord(recordId);
        for (ConsentRecord c : consents) {
            boolean expired = c.expiresAt() != null && Instant.now().isAfter(c.expiresAt());
            if (c.status() == ConsentStatus.REVOKED || c.status() == ConsentStatus.EXPIRED || expired) {
                if (right == CulturalRight.CONTENT_AI_INDEX
                    || right == CulturalRight.CONTENT_AI_PROCESS
                    || right == CulturalRight.CONTENT_EXPORT
                    || right == CulturalRight.MEDIA_DOWNLOAD
                    || right == CulturalRight.MEDIA_REPRODUCE
                    || right == CulturalRight.CONTENT_COMMERCIAL_USE) {
                    return false;
                }
            }
        }

        // Check explicit independent CulturalRightsPolicy
        Optional<CulturalRightsPolicy> policyOpt = governanceRepository.findCulturalRightsPolicy(recordId);
        if (policyOpt.isPresent()) {
            CulturalRightsPolicy p = policyOpt.get();
            boolean policyAllows = switch (right) {
                case RECORD_VISIBILITY -> canReadRecord(userId, false, recordId);
                case MEDIA_VIEW -> p.mediaViewAllowed();
                case MEDIA_DOWNLOAD -> p.mediaDownloadAllowed();
                case MEDIA_REPRODUCE -> p.mediaReproduceAllowed();
                case CONTENT_TRANSLATE -> p.translateAllowed();
                case CONTENT_AI_INDEX -> p.aiIndexAllowed();
                case CONTENT_AI_PROCESS -> p.aiProcessAllowed();
                case LOCATION_PRECISE_DISCLOSURE -> p.preciseLocationAllowed();
                case CONTENT_EXPORT -> p.exportAllowed();
                case CONTENT_COMMERCIAL_USE -> p.commercialUseAllowed();
            };
            if (!policyAllows) {
                return false;
            }
        } else {
            // When no explicit policy exists, strict defaults block commercial use, download, translation, precise coords for non-members
            ArchiveRecord rec = archiveRecordRepository.findById(recordId).orElse(null);
            boolean orgMember = rec != null && userId != null && isActiveOrgMember(userId, rec.getOrganizationId());
            if (!orgMember && (right == CulturalRight.MEDIA_DOWNLOAD
                || right == CulturalRight.MEDIA_REPRODUCE
                || right == CulturalRight.CONTENT_COMMERCIAL_USE
                || right == CulturalRight.LOCATION_PRECISE_DISCLOSURE)) {
                return false;
            }
        }

        // Also enforce Search source policy for AI indexing / processing
        if (right == CulturalRight.CONTENT_AI_INDEX || right == CulturalRight.CONTENT_AI_PROCESS) {
            Integer blocked = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM search_source_policies
                WHERE archive_record_id = ?
                  AND (ai_indexing_allowed = FALSE OR cultural_sensitivity IN ('SACRED_RESTRICTED', 'CONFIDENTIAL'))
                """,
                Integer.class,
                recordId
            );
            return blocked == null || blocked == 0;
        }
        return true;
    }

    private boolean isUserSuspendedOrDeactivated(UUID userId) {
        if (userId == null) return false;
        Optional<UserProfile> profile = userProfileRepository.findById(userId);
        return profile.isPresent() && (profile.get().getStatus() == UserProfile.Status.SUSPENDED
            || profile.get().getStatus() == UserProfile.Status.DEACTIVATED);
    }

    private boolean isActiveOrgMember(UUID userId, UUID orgId) {
        if (userId == null || orgId == null) return false;
        var m = membershipRepository.findByOrganizationIdAndUserId(orgId, userId);
        return m.isPresent() && m.get().getStatus() == OrganizationMembership.Status.ACTIVE;
    }

    private boolean hasOrgPermission(UUID userId, UUID orgId, String code) {
        var m = membershipRepository.findByOrganizationIdAndUserId(orgId, userId);
        if (m.isEmpty() || m.get().getStatus() != OrganizationMembership.Status.ACTIVE) return false;
        Integer cnt = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM role_permissions rp JOIN permissions p ON p.id = rp.permission_id WHERE rp.role_id = ? AND p.code = ?",
            Integer.class, m.get().getRoleId(), code
        );
        return cnt != null && cnt > 0;
    }
}
