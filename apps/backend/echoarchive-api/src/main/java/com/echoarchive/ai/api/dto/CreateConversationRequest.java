package com.echoarchive.ai.api.dto;

import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateConversationRequest(
    @Size(max = 200, message = "Title must not exceed 200 characters")
    String title,
    UUID organizationId,
    @Size(max = 20)
    String preferredLanguage
) {}
