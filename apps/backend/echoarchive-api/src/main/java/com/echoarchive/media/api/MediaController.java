package com.echoarchive.media.api;

import com.echoarchive.media.api.dto.*;
import com.echoarchive.media.domain.model.MediaAsset;
import com.echoarchive.media.domain.service.MediaService;
import com.echoarchive.media.infrastructure.storage.ObjectStorage;
import com.echoarchive.media.infrastructure.storage.PresignedDownload;
import com.echoarchive.media.infrastructure.storage.PresignedUpload;
import com.echoarchive.shared.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Media API controller
 */
@RestController
@RequestMapping("/api/v1")
public class MediaController {
    
    private final MediaService mediaService;
    private final ObjectStorage objectStorage;
    
    public MediaController(
        MediaService mediaService,
        ObjectStorage objectStorage
    ) {
        this.mediaService = mediaService;
        this.objectStorage = objectStorage;
    }
    
    @PostMapping("/media/upload/initiate")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UploadResponse> initiateUpload(
        @CurrentUser UUID userId,
        @RequestBody CreateUploadRequest request
    ) {
        var asset = mediaService.initiateUpload(
            userId,
            request.organizationId(),
            request.archiveRecordId(),
            request.originalFilename(),
            request.contentType(),
            request.fileSizeBytes(),
            MediaAsset.Visibility.valueOf(request.visibility())
        );
        
        return ResponseEntity.ok(toUploadResponse(asset));
    }
    
    @PostMapping("/media/{assetId}/upload/url")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PresignedUploadResponse> createUploadUrl(
        @PathVariable UUID assetId,
        @CurrentUser UUID userId,
        @RequestBody(required = false) Map<String, String> metadata
    ) {
        var contentType = metadata != null ? metadata.getOrDefault("contentType", "") : "";
        var presignedUpload = mediaService.createUploadUrl(assetId, userId, contentType);
        
        return ResponseEntity.ok(new PresignedUploadResponse(
            "PUT",
            presignedUpload.getUploadUrl(),
            presignedUpload.getExpiration().getSeconds(),
            ""
        ));
    }
    
    @PostMapping("/media/{assetId}/verify")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UploadResponse> verifyUpload(
        @PathVariable UUID assetId,
        @CurrentUser UUID userId
    ) {
        var asset = mediaService.verifyUpload(assetId, userId);
        
        return ResponseEntity.ok(toUploadResponse(asset));
    }
    
    @PostMapping("/media/{assetId}/download")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PresignedDownloadResponse> createDownloadUrl(
        @PathVariable UUID assetId,
        @CurrentUser UUID userId
    ) {
        var presignedDownload = mediaService.createDownloadUrl(assetId, userId);
        
        return ResponseEntity.ok(new PresignedDownloadResponse(
            "GET",
            presignedDownload.getDownloadUrl(),
            presignedDownload.getExpiration().getSeconds(),
            ""
        ));
    }
    
    @DeleteMapping("/media/{assetId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> deleteMedia(
        @PathVariable UUID assetId,
        @CurrentUser UUID userId
    ) {
        mediaService.deleteMediaAsset(assetId, userId);
        return ResponseEntity.noContent().build();
    }
    
    @GetMapping("/media/organization/{organizationId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<MediaListResponse> listAssetsByOrganization(
        @PathVariable UUID organizationId,
        @CurrentUser UUID userId
    ) {
        var assets = mediaService.listAssetsByOrganization(userId, organizationId);
        
        return ResponseEntity.ok(new MediaListResponse(
            assets.stream().map(this::toResponse).toList(),
            assets.size(),
            0,
            assets.size()
        ));
    }
    
    @GetMapping("/media/record/{recordId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<MediaListResponse> listAssetsByRecord(
        @PathVariable UUID recordId,
        @CurrentUser UUID userId
    ) {
        var assets = mediaService.listAssetsByRecord(userId, recordId);
        
        return ResponseEntity.ok(new MediaListResponse(
            assets.stream().map(this::toResponse).toList(),
            assets.size(),
            0,
            assets.size()
        ));
    }
    
    @GetMapping("/media/{assetId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<MediaResponse> getMediaAsset(@PathVariable UUID assetId) {
        var asset = mediaService.getMediaAsset(assetId);
        return ResponseEntity.ok(toResponse(asset));
    }
    
    private UploadResponse toUploadResponse(MediaAsset asset) {
        return new UploadResponse(
            asset.getId(),
            asset.getOrganizationId(),
            asset.getArchiveRecordId(),
            asset.getOriginalFilename(),
            asset.getObjectKey(),
            asset.getBucketName(),
            asset.getDetectedMimeType(),
            asset.getFileSizeBytes(),
            asset.getStatus().name(),
            asset.getVisibility().name(),
            asset.getCreatedAt()
        );
    }
    
    private MediaResponse toResponse(MediaAsset asset) {
        return new MediaResponse(
            asset.getId(),
            asset.getOrganizationId(),
            asset.getArchiveRecordId(),
            asset.getUploadedById(),
            asset.getOriginalFilename(),
            asset.getObjectKey(),
            asset.getBucketName(),
            asset.getMediaType().name(),
            asset.getDetectedMimeType(),
            asset.getFileExtension(),
            asset.getFileSizeBytes(),
            asset.getChecksumSha256(),
            asset.getStatus().name(),
            asset.getVisibility().name(),
            asset.getCreatedAt(),
            asset.getVerifiedAt(),
            asset.getUpdatedAt()
        );
    }
}
