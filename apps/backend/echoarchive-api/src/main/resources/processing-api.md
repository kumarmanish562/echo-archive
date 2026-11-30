# Processing API Documentation

## Endpoints

### Request Processing

**POST** `/api/v1/processing/assets/{assetId}/jobs`

Request processing for a media asset.

**Request Body:**
```json
{
  "processingTypes": ["TEXT_EXTRACTION", "METADATA_EXTRACTION"],
  "priority": "NORMAL"
}
```

**Response:**
```json
[
  {
    "jobId": "uuid",
    "mediaAssetId": "uuid",
    "processingType": "TEXT_EXTRACTION",
    "processorVersion": "1.0.0",
    "status": "QUEUED",
    "attemptCount": 0,
    "maxAttempts": 5,
    "createdAt": "2024-01-01T00:00:00Z",
    "updatedAt": "2024-01-01T00:00:00Z"
  }
]
```

### Get Job Details

**GET** `/api/v1/processing/jobs/{jobId}`

Get processing job details.

**Response:**
```json
{
  "jobId": "uuid",
  "mediaAssetId": "uuid",
  "processingType": "TEXT_EXTRACTION",
  "processorVersion": "1.0.0",
  "status": "RUNNING",
  "attemptCount": 1,
  "maxAttempts": 5,
  "startedAt": "2024-01-01T00:00:00Z",
  "createdAt": "2024-01-01T00:00:00Z",
  "updatedAt": "2024-01-01T00:00:00Z"
}
```

### List Jobs

**GET** `/api/v1/processing/jobs`

List all processing jobs for the current user.

**Response:**
```json
[
  {
    "jobId": "uuid",
    "mediaAssetId": "uuid",
    "processingType": "TEXT_EXTRACTION",
    "status": "COMPLETED",
    "attemptCount": 1,
    "createdAt": "2024-01-01T00:00:00Z"
  }
]
```

### Retry Failed Job

**POST** `/api/v1/processing/jobs/{jobId}/retry`

Retry a failed processing job.

**Response:**
```json
{
  "jobId": "uuid",
  "status": "QUEUED",
  "attemptCount": 2
}
```

### Cancel Job

**POST** `/api/v1/processing/jobs/{jobId}/cancel`

Cancel a queued or running job.

**Response:**
```json
{
  "jobId": "uuid",
  "status": "CANCELLED"
}
```

### Get Job Results

**GET** `/api/v1/processing/jobs/{jobId}/results`

Get processing results for a job.

**Response:**
```json
[
  {
    "resultId": "uuid",
    "jobId": "uuid",
    "resultType": "TEXT_EXTRACTION",
    "status": "REVIEW_PENDING",
    "textContent": "Extracted text content...",
    "createdAt": "2024-01-01T00:00:00Z"
  }
]
```

### Review Result

**POST** `/api/v1/processing/results/{resultId}/review`

Submit review decision for a result.

**Request Body:**
```json
{
  "decision": "APPROVE",
  "comment": "Text looks accurate"
}
```

**Response:**
```json
{
  "resultId": "uuid",
  "status": "APPROVED"
}
```

### Get Processing Summary

**GET** `/api/v1/processing/assets/{assetId}/summary`

Get processing summary for a media asset.

**Response:**
```json
{
  "totalJobs": 3,
  "queuedJobs": 1,
  "runningJobs": 0,
  "completedJobs": 2,
  "failedJobs": 0,
  "reviewPendingResults": 1
}
```
