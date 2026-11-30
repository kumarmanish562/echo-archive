package com.echoarchive.media.domain.repository;

import java.util.List;
import java.util.UUID;

/**
 * Repository interface for media access control decisions
 */
public interface MediaAccessControlRepository {
    
    boolean canUserViewMedia(UUID userId, UUID mediaId);
    
    boolean canUserDownloadMedia(UUID userId, UUID mediaId);
    
    boolean canUserUploadMedia(UUID userId, UUID organizationId);
    
    boolean canUserDeleteMedia(UUID userId, UUID mediaId);
    
    List<UUID> getAccessibleMediaIds(UUID userId);
    
    List<UUID> getMediaIdsByOrganization(UUID userId, UUID organizationId);
}
