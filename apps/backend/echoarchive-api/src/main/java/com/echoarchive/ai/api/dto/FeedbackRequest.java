package com.echoarchive.ai.api.dto;

import com.echoarchive.ai.domain.model.AiFeedback;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FeedbackRequest(
    @NotNull(message = "Rating is required")
    AiFeedback.Rating rating,
    @Size(max = 100)
    String reason,
    @Size(max = 1000)
    String comment
) {}
