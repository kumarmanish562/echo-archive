package com.echoarchive.search.domain.model;

public enum IndexingJobStatus {
    QUEUED,
    RUNNING,
    COMPLETED,
    FAILED,
    RETRY_WAIT,
    SKIPPED
}
