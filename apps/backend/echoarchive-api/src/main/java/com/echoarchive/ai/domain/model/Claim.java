package com.echoarchive.ai.domain.model;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record Claim(
    UUID id,
    String claimKey,
    String text,
    GroundingStatus groundingStatus,
    List<String> evidenceIds,
    List<String> citationIds,
    Double confidence,
    Map<String, String> evidenceRelationships
) {
    public enum GroundingStatus {
        SUPPORTED,
        PARTIAL,
        UNSUPPORTED
    }
}
