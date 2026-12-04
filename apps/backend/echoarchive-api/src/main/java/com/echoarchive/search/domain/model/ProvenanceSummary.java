package com.echoarchive.search.domain.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Immutable provenance metadata carried on every knowledge document, chunk, and search hit.
 */
public record ProvenanceSummary(
    String sourceType,
    String sourceName,
    String attributionStatement,
    String rightsReference,
    String verificationStatus,
    Double confidence,
    Instant verifiedAt,
    Map<String, Object> extra
) {
    public static ProvenanceSummary empty() {
        return new ProvenanceSummary(null, null, null, null, "UNVERIFIED", null, null, Map.of());
    }
}
