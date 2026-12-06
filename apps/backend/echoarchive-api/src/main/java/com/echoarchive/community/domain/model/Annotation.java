package com.echoarchive.community.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record Annotation(
    UUID id,
    UUID organizationId,
    UUID archiveRecordId,
    int sourceVersion,
    AnnotationTargetType targetType,
    UUID targetId,
    Map<String, Object> targetReference,
    UUID createdBy,
    String content,
    List<Map<String, Object>> editHistory,
    AnnotationType annotationType,
    AnnotationStatus status,
    UUID resolvedBy,
    Instant resolvedAt,
    long version,
    Instant createdAt,
    Instant updatedAt
) {}
