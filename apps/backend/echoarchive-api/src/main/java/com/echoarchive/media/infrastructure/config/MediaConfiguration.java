package com.echoarchive.media.infrastructure.config;

import com.echoarchive.media.infrastructure.storage.MinioObjectStorage;
import com.echoarchive.media.infrastructure.storage.ObjectStorage;
import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Media configuration for object storage
 */
@Configuration
public class MediaConfiguration {
    
    @Value("${minio.endpoint:http://localhost:9000}")
    private String endpoint;
    
    @Value("${minio.access-key:minioadmin}")
    private String accessKey;
    
    @Value("${minio.secret-key:minioadmin}")
    private String secretKey;
    
    @Value("${minio.bucket-name:echoarchive-media}")
    private String bucketName;
    
    @Value("${minio.use-ssl:false}")
    private boolean useSsl;
    
    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder()
            .endpoint(endpoint)
            .credentials(accessKey, secretKey)
            .build();
    }
    
    @Bean
    public ObjectStorage objectStorage(MinioClient minioClient) {
        return new MinioObjectStorage(minioClient, bucketName);
    }
}
