package com.echoarchive.collection.api.dto;

import java.util.UUID;

public record UpdateCollectionRequest(
    UUID organizationId,
    String name,
    String slug,
    String description,
    UUID coverAssetId,
    String visibility
) {}
