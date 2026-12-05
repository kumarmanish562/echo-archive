package com.echoarchive.ai.api;

import com.echoarchive.ai.api.dto.FeedbackRequest;
import com.echoarchive.ai.domain.model.AiFeedback;
import com.echoarchive.ai.domain.service.AiConversationService;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ai/messages")
public class AiFeedbackController {

    private final AiConversationService conversationService;

    public AiFeedbackController(AiConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @PostMapping("/{id}/feedback")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AiFeedback> submitFeedback(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        @Valid @RequestBody FeedbackRequest request
    ) {
        return ResponseEntity.ok(conversationService.submitFeedback(
            id, userId, request.rating(), request.reason(), request.comment()
        ));
    }
}
