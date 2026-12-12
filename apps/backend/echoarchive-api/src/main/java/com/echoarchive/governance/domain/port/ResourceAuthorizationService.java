package com.echoarchive.governance.domain.port;

import com.echoarchive.governance.domain.model.GovernanceModels.CulturalRight;

import java.util.UUID;

/**
 * Central cross-cutting resource authorization boundary ensuring tenant isolation,
 * independent cultural/media/AI/location permissions, and live consent revocation enforcement.
 */
public interface ResourceAuthorizationService {

    boolean canReadRecord(UUID userId, boolean platformAdmin, UUID recordId);

    boolean canUpdateRecord(UUID userId, boolean platformAdmin, UUID recordId);

    boolean canDownloadAsset(UUID userId, boolean platformAdmin, UUID assetId);

    boolean canUseForAiIndexing(UUID userId, boolean platformAdmin, UUID recordId);

    boolean canViewPreciseLocation(UUID userId, boolean platformAdmin, UUID locationId);

    boolean hasRightForRecord(UUID userId, boolean platformAdmin, UUID recordId, CulturalRight right);
}
