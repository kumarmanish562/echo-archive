package com.echoarchive.media.infrastructure.storage;

import io.minio.*;
import io.minio.errors.*;
import io.minio.http.Method;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.net.URL;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * MinIO implementation of ObjectStorage interface
 */
@Component
public class MinioObjectStorage implements ObjectStorage {
    
    private final MinioClient minioClient;
    private final String bucketName;
    
    public MinioObjectStorage(MinioClient minioClient, String bucketName) {
        this.minioClient = minioClient;
        this.bucketName = bucketName;
    }
    
    @Override
    public PresignedUpload createUploadUrl(String objectKey, String contentType, Duration expiration) {
        try {
            // Generate presigned PUT URL
            String url = minioClient.getPresignedObjectUrl(
                GetPresignedObjectUrlArgs.builder()
                    .method(Method.PUT)
                    .bucket(bucketName)
                    .object(objectKey)
                    .expiry((int) expiration.toSeconds())
                    .build()
            );
            
            return new PresignedUpload(java.net.URI.create(url).toURL(), expiration);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create presigned upload URL", e);
        }
    }
    
    @Override
    public PresignedDownload createDownloadUrl(String objectKey, Duration expiration) {
        try {
            // Generate presigned GET URL
            String url = minioClient.getPresignedObjectUrl(
                GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(bucketName)
                    .object(objectKey)
                    .expiry((int) expiration.toSeconds())
                    .build()
            );
            
            return new PresignedDownload(java.net.URI.create(url).toURL(), expiration);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create presigned download URL", e);
        }
    }
    
    @Override
    public StorageObjectMetadata getObjectMetadata(String objectKey) {
        try {
            StatObjectResponse stat = minioClient.statObject(
                StatObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectKey)
                    .build()
            );
            
            return new StorageObjectMetadata(
                objectKey,
                stat.contentType(),
                stat.size(),
                stat.etag(),
                stat.lastModified().toInstant()
            );
        } catch (Exception e) {
            throw new RuntimeException("Failed to get object metadata", e);
        }
    }
    
    @Override
    public boolean objectExists(String objectKey) {
        try {
            minioClient.statObject(
                StatObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectKey)
                    .build()
            );
            return true;
        } catch (ErrorResponseException e) {
            if (e.errorResponse().code().equals("NoSuchKey")) {
                return false;
            }
            throw new RuntimeException("Failed to check object existence", e);
        } catch (Exception e) {
            throw new RuntimeException("Failed to check object existence", e);
        }
    }
    
    @Override
    public InputStream readObject(String objectKey) {
        try {
            return minioClient.getObject(
                GetObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectKey)
                    .build()
            );
        } catch (Exception e) {
            throw new RuntimeException("Failed to read object", e);
        }
    }
    
    @Override
    public void deleteObject(String objectKey) {
        try {
            minioClient.removeObject(
                RemoveObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectKey)
                    .build()
            );
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete object", e);
        }
    }
    
    @Override
    public String getBucketName() {
        return bucketName;
    }
}