package com.echoarchive.media.domain.repository;

import com.echoarchive.media.domain.model.MediaAsset;
import com.echoarchive.media.domain.model.MediaStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for media asset management
 */
public interface MediaAssetRepository {
    
    Optional<MediaAsset> findById(UUID id);
    
    Optional<MediaAsset> findByObjectKey(String objectKey);
    
    List<MediaAsset> findByOrganizationId(UUID organizationId);
    
    List<MediaAsset> findByArchiveRecordId(UUID archiveRecordId);
    
    List<MediaAsset> findByUploadedById(UUID userId);
    
    List<MediaAsset> findByStatus(MediaStatus status);
    
    List<MediaAsset> findAvailableAssetsForRecord(UUID recordId);
    
    MediaAsset save(MediaAsset asset);
    
    void delete(MediaAsset asset);
}