package com.echoarchive.media.infrastructure.storage;

import java.io.InputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Storage provider interface for object storage operations
 */
public interface ObjectStorage {
    
    /**
     * Create a presigned upload URL
     */
    PresignedUpload createUploadUrl(
        String objectKey,
        String contentType,
        Duration expiration
    );
    
    /**
     * Create a presigned download URL
     */
    PresignedDownload createDownloadUrl(
        String objectKey,
        Duration expiration
    );
    
    /**
     * Get object metadata
     */
    StorageObjectMetadata getObjectMetadata(String objectKey);
    
    /**
     * Check if object exists
     */
    boolean objectExists(String objectKey);
    
    /**
     * Read object content
     */
    InputStream readObject(String objectKey);
    
    /**
     * Delete object
     */
    void deleteObject(String objectKey);
    
    /**
     * Get storage configuration
     */
    String getBucketName();
    
    /**
     * Generate object key for upload
     */
    default String generateObjectKey(String originalFilename, String contentType) {
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        return "uploads/" + UUID.randomUUID() + extension;
    }
}