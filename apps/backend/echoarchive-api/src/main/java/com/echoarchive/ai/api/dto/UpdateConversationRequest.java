package com.echoarchive.ai.api.dto;

import com.echoarchive.ai.domain.model.ConversationStatus;
import jakarta.validation.constraints.Size;

public record UpdateConversationRequest(
    @Size(max = 200, message = "Title must not exceed 200 characters")
    String title,
    ConversationStatus status
) {}
