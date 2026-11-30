package com.echoarchive.media.domain.repository;

import com.echoarchive.media.domain.model.MediaAsset;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Repository implementation for media access control decisions
 */
public class MediaAccessControlRepositoryImpl implements MediaAccessControlRepository {
    
    private final MediaAssetRepository mediaAssetRepository;
    
    public MediaAccessControlRepositoryImpl(MediaAssetRepository mediaAssetRepository) {
        this.mediaAssetRepository = mediaAssetRepository;
    }
    
    @Override
    public boolean canUserViewMedia(UUID userId, UUID mediaId) {
        MediaAsset media = mediaAssetRepository.findById(mediaId)
            .orElseThrow(() -> new IllegalArgumentException("Media not found: " + mediaId));
        
        if (media.getVisibility() == MediaAsset.Visibility.PUBLIC) {
            return true;
        }
        
        return media.getOrganizationId().equals(userId) ||
               media.getUploadedById().equals(userId) ||
               media.getOrganizationId().equals(userId);
    }
    
    @Override
    public boolean canUserDownloadMedia(UUID userId, UUID mediaId) {
        MediaAsset media = mediaAssetRepository.findById(mediaId)
            .orElseThrow(() -> new IllegalArgumentException("Media not found: " + mediaId));
        
        if (media.getVisibility() == MediaAsset.Visibility.PUBLIC) {
            return true;
        }
        
        return media.getOrganizationId().equals(userId) ||
               media.getUploadedById().equals(userId);
    }
    
    @Override
    public boolean canUserUploadMedia(UUID userId, UUID organizationId) {
        return userId.equals(organizationId) || 
               mediaAssetRepository.findByOrganizationId(organizationId).stream()
                   .anyMatch(m -> m.getUploadedById().equals(userId));
    }
    
    @Override
    public boolean canUserDeleteMedia(UUID userId, UUID mediaId) {
        MediaAsset media = mediaAssetRepository.findById(mediaId)
            .orElseThrow(() -> new IllegalArgumentException("Media not found: " + mediaId));
        
        return media.getUploadedById().equals(userId) ||
               media.getOrganizationId().equals(userId);
    }
    
    @Override
    public List<UUID> getAccessibleMediaIds(UUID userId) {
        var allAssets = mediaAssetRepository.findByUploadedById(userId);
        
        return allAssets.stream()
            .map(MediaAsset::getId)
            .collect(Collectors.toList());
    }
    
    @Override
    public List<UUID> getMediaIdsByOrganization(UUID userId, UUID organizationId) {
        var assets = mediaAssetRepository.findByOrganizationId(organizationId);
        
        return assets.stream()
            .filter(asset -> canUserViewMedia(userId, asset.getId()))
            .map(MediaAsset::getId)
            .collect(Collectors.toList());
    }
}
