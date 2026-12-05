package com.echoarchive.ai.domain.model;

import java.util.List;

public record EvidenceSufficiency(
    Status status,
    String rationale,
    List<String> conflictDescriptions,
    int selectedEvidenceCount,
    int distinctRecordCount
) {
    public enum Status {
        SUFFICIENT,
        PARTIAL,
        INSUFFICIENT,
        CONFLICTING,
        RESTRICTED
    }
}
