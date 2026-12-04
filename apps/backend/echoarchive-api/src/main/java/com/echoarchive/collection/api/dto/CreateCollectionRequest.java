package com.echoarchive.collection.api.dto;

import java.util.UUID;

public record CreateCollectionRequest(
    UUID organizationId,
    String name,
    String slug,
    String description,
    String visibility
) {}
