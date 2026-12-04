package com.echoarchive.search.domain.model;

/**
 * Lifecycle statuses for versioned search indexes.
 * Only one index version may be ACTIVE at any moment.
 */
public enum IndexVersionStatus {
    PENDING,
    BUILDING,
    VALIDATED,
    ACTIVE,
    RETIRED,
    FAILED
}
