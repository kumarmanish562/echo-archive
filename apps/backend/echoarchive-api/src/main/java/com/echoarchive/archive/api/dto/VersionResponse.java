package com.echoarchive.archive.api.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * DTO for archive record version
 */
public record VersionResponse(
    UUID id,
    UUID archiveRecordId,
    int versionNumber,
    Map<String, Object> snapshot,
    String changeSummary,
    UUID changedById,
    Instant createdAt
) {
}