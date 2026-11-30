# EchoArchive Media API Documentation

## Overview
The Media API provides functionality for uploading, managing, and downloading media assets associated with archive records.

## Endpoints

### 1. Initiate Upload
**POST** `/api/v1/media/upload/initiate`

Initiates a new media upload and creates a media asset record.

**Request Body:**
```json
{
  "organizationId": "uuid",
  "archiveRecordId": "uuid",
  "originalFilename": "image.jpg",
  "contentType": "image/jpeg",
  "fileSizeBytes": 1048576,
  "visibility": "ORGANIZATION"
}
```

**Response:**
```json
{
  "id": "uuid",
  "organizationId": "uuid",
  "archiveRecordId": "uuid",
  "originalFilename": "image.jpg",
  "objectKey": "uploads/uuid.jpg",
  "bucketName": "echoarchive-media",
  "contentType": "image/jpeg",
  "fileSizeBytes": 1048576,
  "status": "INITIATED",
  "visibility": "ORGANIZATION",
  "createdAt": "2024-01-01T00:00:00Z"
}
```

### 2. Create Upload URL
**POST** `/api/v1/media/{assetId}/upload/url`

Creates a presigned URL for direct upload to object storage.

**Request Body (optional):**
```json
{
  "contentType": "image/jpeg"
}
```

**Response:**
```json
{
  "method": "PUT",
  "url": "https://minio.example.com/echoarchive-media/uploads/uuid.jpg?X-Amz-Algorithm=AWS4-HMAC-SHA256&...",
  "expirationSeconds": 3600,
  "objectKey": "uploads/uuid.jpg"
}
```

### 3. Verify Upload
**POST** `/api/v1/media/{assetId}/verify`

Verifies that the upload was successful and the file exists in object storage.

**Response:**
```json
{
  "id": "uuid",
  "organizationId": "uuid",
  "archiveRecordId": "uuid",
  "originalFilename": "image.jpg",
  "objectKey": "uploads/uuid.jpg",
  "bucketName": "echoarchive-media",
  "contentType": "image/jpeg",
  "fileSizeBytes": 1048576,
  "checksumSha256": "abc123...",
  "status": "VERIFIED",
  "visibility": "ORGANIZATION",
  "createdAt": "2024-01-01T00:00:00Z",
  "verifiedAt": "2024-01-01T00:05:00Z",
  "updatedAt": "2024-01-01T00:05:00Z"
}
```

### 4. Create Download URL
**POST** `/api/v1/media/{assetId}/download`

Creates a presigned URL for downloading the media asset.

**Response:**
```json
{
  "method": "GET",
  "url": "https://minio.example.com/echoarchive-media/uploads/uuid.jpg?X-Amz-Algorithm=AWS4-HMAC-SHA256&...",
  "expirationSeconds": 900,
  "objectKey": "uploads/uuid.jpg"
}
```

### 5. Get Media Asset
**GET** `/api/v1/media/{assetId}`

Retrieves a specific media asset by ID.

**Response:**
```json
{
  "id": "uuid",
  "organizationId": "uuid",
  "archiveRecordId": "uuid",
  "uploadedById": "uuid",
  "originalFilename": "image.jpg",
  "objectKey": "uploads/uuid.jpg",
  "bucketName": "echoarchive-media",
  "mediaType": "IMAGE",
  "contentType": "image/jpeg",
  "fileExtension": ".jpg",
  "fileSizeBytes": 1048576,
  "checksumSha256": "abc123...",
  "status": "VERIFIED",
  "visibility": "ORGANIZATION",
  "createdAt": "2024-01-01T00:00:00Z",
  "verifiedAt": "2024-01-01T00:05:00Z",
  "updatedAt": "2024-01-01T00:05:00Z"
}
```

### 6. List Assets by Organization
**GET** `/api/v1/media/organization/{organizationId}`

Lists all media assets for an organization.

**Response:**
```json
{
  "assets": [
    {
      "id": "uuid",
      "organizationId": "uuid",
      "archiveRecordId": "uuid",
      "originalFilename": "image.jpg",
      "objectKey": "uploads/uuid.jpg",
      "bucketName": "echoarchive-media",
      "mediaType": "IMAGE",
      "contentType": "image/jpeg",
      "fileExtension": ".jpg",
      "fileSizeBytes": 1048576,
      "status": "VERIFIED",
      "visibility": "ORGANIZATION",
      "createdAt": "2024-01-01T00:00:00Z"
    }
  ],
  "totalCount": 1,
  "page": 0,
  "pageSize": 1
}
```

### 7. List Assets by Record
**GET** `/api/v1/media/record/{recordId}`

Lists all media assets associated with a specific archive record.

**Response:**
```json
{
  "assets": [
    {
      "id": "uuid",
      "organizationId": "uuid",
      "archiveRecordId": "uuid",
      "originalFilename": "image.jpg",
      "objectKey": "uploads/uuid.jpg",
      "bucketName": "echoarchive-media",
      "mediaType": "IMAGE",
      "contentType": "image/jpeg",
      "fileExtension": ".jpg",
      "fileSizeBytes": 1048576,
      "status": "VERIFIED",
      "visibility": "ORGANIZATION",
      "createdAt": "2024-01-01T00:00:00Z"
    }
  ],
  "totalCount": 1,
  "page": 0,
  "pageSize": 1
}
```

### 8. Delete Media Asset
**DELETE** `/api/v1/media/{assetId}`

Deletes a media asset from both object storage and database.

## Authentication
All endpoints require authentication with a valid JWT token.

## Security
- Users can only access media assets they uploaded or assets in their organization
- Public assets are accessible to all authenticated users
- Download URLs expire after 15 minutes
- Upload URLs expire after 1 hour

## Error Responses
- **401 Unauthorized**: Invalid or missing authentication token
- **403 Forbidden**: User does not have permission to access this media
- **404 Not Found**: Media asset not found
- **400 Bad Request**: Invalid request parameters
