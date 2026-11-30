# Media Processing Architecture

## Overview

The media processing pipeline processes media assets asynchronously using an event-driven architecture with Apache Kafka.

## Architecture Diagram

```
┌─────────────────┐     ┌─────────────────┐     ┌─────────────────┐
│                 │     │                 │     │                 │
│   Media Module  │────>│Transactional Outbox│────>│  Kafka          │
│   (API)         │     │(Database)         │     │  (Topics)       │
│                 │     │                 │     │                 │
└─────────────────┘     └─────────────────┘     └────────┬────────┘
                                                         │
                                                         │
                                                         ▼
┌─────────────────┐     ┌─────────────────┐     ┌─────────────────┐
│                 │     │                 │     │                 │
│ Processing      │<────│Processing Worker│<────│Processing Job   │
│ Worker          │     │(Consumer)       │     │ Engine          │
│                 │     │                 │     │                 │
└─────────────────┘     └─────────────────┘     └─────────────────┘
```

## Components

### Media Module
- Publishes outbox events after media verification
- Provides processing status API

### Transactional Outbox
- Stores events in PostgreSQL within same transaction as media update
- Ensures reliable event delivery even if Kafka is unavailable

### Kafka
- **echoarchive.processing.requested.v1**: Processing job requests
- **echoarchive.processing.completed.v1**: Processing completion events
- **echoarchive.processing.failed.v1**: Processing failure events
- **echoarchive.processing.dlq.v1**: Dead-letter queue for invalid events

### Processing Worker
- Consumes Kafka events
- Creates processing jobs
- Executes processors
- Stores results

## Event Flow

1. Media asset is uploaded and verified
2. Processing job is created
3. Event is stored in outbox table
4. Publisher reads outbox and sends to Kafka
5. Worker consumes event and creates processing job
6. Processor executes based on media type
7. Results are stored in database
8. Status is updated

## Processing Types

- **METADATA_EXTRACTION**: Extract technical metadata
- **TEXT_EXTRACTION**: Extract text from documents
- **OCR_PROCESSING**: OCR scanned documents
- **SPEECH_TO_TEXT**: Transcribe audio
- **IMAGE_ANALYSIS**: Analyze images
- **AUDIO_ANALYSIS**: Analyze audio files
- **VIDEO_ANALYSIS**: Analyze video files

## Retry Policy

- Initial attempt: immediate
- Retry 2: 30 seconds
- Retry 3: 2 minutes
- Retry 4: 10 minutes
- Retry 5: 30 minutes

## Error Handling

- Transient errors (network, timeout): retry
- Permanent errors (corrupt file, unsupported format): mark as failed
- Dead-letter queue for invalid events
