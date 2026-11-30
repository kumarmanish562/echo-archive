package com.echoarchive.language.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for script
 */
public record ScriptResponse(
    UUID id,
    String code,
    String name,
    String unicodeScript,
    boolean rightToLeft,
    Instant createdAt
) {}
