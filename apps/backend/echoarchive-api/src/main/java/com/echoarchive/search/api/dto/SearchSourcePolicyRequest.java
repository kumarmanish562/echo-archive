package com.echoarchive.search.api.dto;

import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.model.SearchSourcePolicy;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record SearchSourcePolicyRequest(
    @NotNull KnowledgeSourceType sourceType,
    @NotNull UUID sourceId,
    @NotNull UUID organizationId,
    UUID archiveRecordId,
    UUID collectionId,
    boolean aiIndexingAllowed,
    boolean publicSearchAllowed,
    @NotNull SearchSourcePolicy.CulturalSensitivity culturalSensitivity,
    String restrictionReason
) {}
