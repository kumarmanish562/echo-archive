package com.echoarchive.search.api.dto;

import com.echoarchive.search.domain.model.KnowledgeSourceType;

import java.util.UUID;

public record ReindexRequest(
    UUID organizationId,
    KnowledgeSourceType sourceType,
    UUID sourceId,
    String providerId,
    Boolean autoActivate,
    Boolean forceReembed,
    String idempotencyKey
) {}
