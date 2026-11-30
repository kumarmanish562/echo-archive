# EchoArchive Media Module Overview

## Architecture

### Domain Layer
- **MediaAsset**: Core domain model representing uploaded media files
- **UploadSession**: Tracks multipart upload progress
- **MediaType**: Enumeration for media types (IMAGE, VIDEO, AUDIO, DOCUMENT, MODEL_3D)
- **MediaStatus**: Status of media asset (INITIATED, UPLOADED, PROCESSING, VERIFIED, DEGRADED, DELETED)
- **MediaPolicy**: Access control policy for media assets

### Service Layer
- **MediaService**: Business logic for media operations
  - Create upload sessions
  - Initiate uploads
  - Create presigned URLs
  - Verify uploads
  - Download assets
  - Delete assets
  - List assets by organization/record

### Infrastructure Layer
- **ObjectStorage**: Interface for object storage operations
- **MinioObjectStorage**: MinIO implementation
- **PresignedUpload/Download**: Presigned URL models
- **StorageObjectMetadata**: Object metadata from storage

### API Layer
- **MediaController**: REST API endpoints
- **DTOs**: Request/Response models

### Persistence Layer
- **MediaAssetEntity**: JPA entity for media assets
- **UploadSessionEntity**: JPA entity for upload sessions
- **Repositories**: JPA implementations

## Database Schema

### media_assets Table
| Column | Type | Description |
|--------|------|-------------|
| id | UUID | Primary key |
| organization_id | UUID | Organization ID |
| archive_record_id | UUID | Associated archive record |
| uploaded_by_id | UUID | User who uploaded |
| original_filename | VARCHAR(255) | Original filename |
| object_key | VARCHAR(512) | Storage object key |
| bucket_name | VARCHAR(255) | Storage bucket |
| media_type | VARCHAR(50) | Type of media |
| detected_mime_type | VARCHAR(255) | Detected MIME type |
| file_extension | VARCHAR(20) | File extension |
| file_size_bytes | BIGINT | File size |
| checksum_sha256 | VARCHAR(64) | SHA-256 checksum |
| status | VARCHAR(50) | Asset status |
| visibility | VARCHAR(50) | Access visibility |
| created_at | TIMESTAMP | Creation time |
| verified_at | TIMESTAMP | Verification time |
| updated_at | TIMESTAMP | Update time |

### upload_sessions Table
| Column | Type | Description |
|--------|------|-------------|
| id | UUID | Primary key |
| organization_id | UUID | Organization ID |
| uploaded_by_id | UUID | User who uploaded |
| session_key | VARCHAR(512) | Session identifier |
| original_filename | VARCHAR(255) | Original filename |
| content_type | VARCHAR(255) | Content type |
| total_size_bytes | BIGINT | Total file size |
| total_parts | INTEGER | Number of parts |
| completed_parts | INTEGER | Completed parts |
| status | VARCHAR(50) | Session status |
| created_at | TIMESTAMP | Creation time |
| expires_at | TIMESTAMP | Expiration time |
| completed_at | TIMESTAMP | Completion time |

## Configuration

### MinIO Configuration
```yaml
minio:
  endpoint: http://localhost:9000
  access-key: minioadmin
  secret-key: minioadmin
  bucket-name: echoarchive-media
  use-ssl: false
```

### Media Configuration
```yaml
media:
  upload:
    max-file-size: 10737418240  # 10GB
    max-concurrent-uploads: 10
    session-expiration-hours: 24
    verification-enabled: true

presigned-url:
  upload-expiration-minutes: 60
  download-expiration-minutes: 15
```

## Usage Examples

### Upload a File
1. **Initiate Upload**
   ```bash
   POST /api/v1/media/upload/initiate
   {
     "organizationId": "uuid",
     "archiveRecordId": "uuid",
     "originalFilename": "image.jpg",
     "contentType": "image/jpeg",
     "fileSizeBytes": 1048576,
     "visibility": "ORGANIZATION"
   }
   ```

2. **Create Upload URL**
   ```bash
   POST /api/v1/media/{assetId}/upload/url
   {
     "contentType": "image/jpeg"
   }
   ```

3. **Upload File**
   ```bash
   PUT {presignedUrl}
   Content-Type: image/jpeg
   [File Content]
   ```

4. **Verify Upload**
   ```bash
   POST /api/v1/media/{assetId}/verify
   ```

### Download a File
1. **Create Download URL**
   ```bash
   POST /api/v1/media/{assetId}/download
   ```

2. **Download File**
   ```bash
   GET {presignedUrl}
   ```

## Security Considerations
- Use HTTPS in production
- Implement rate limiting
- Validate file types
- Scan for malware
- Implement access controls
- Monitor storage usage

## Testing
Run integration tests to verify:
- Upload flow
- Download flow
- Access controls
- Presigned URL generation
- Storage integration

## Future Enhancements
- Thumbnail generation
- Video transcoding
- Document preview generation
- Media processing pipeline
- CDN integration
- Backup/replication
