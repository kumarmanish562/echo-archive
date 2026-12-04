package com.echoarchive.search.domain.model;

public enum IndexingJobType {
    FULL_REINDEX,
    INCREMENTAL_SOURCE,
    PERMISSION_SYNC,
    MODEL_MIGRATION
}
