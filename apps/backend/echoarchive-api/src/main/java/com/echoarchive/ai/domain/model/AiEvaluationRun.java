package com.echoarchive.ai.domain.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AiEvaluationRun(
    UUID id,
    String datasetVersion,
    String provider,
    String modelName,
    int queryCount,
    double groundednessScore,
    double citationPrecision,
    double citationCoverage,
    double abstentionAccuracy,
    int permissionLeakageCount,
    double avgLatencyMs,
    Map<String, Object> details,
    UUID evaluatedBy,
    Instant createdAt
) {}
