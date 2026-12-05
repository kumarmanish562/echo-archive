package com.echoarchive.ai.api;

import com.echoarchive.ai.api.dto.*;
import com.echoarchive.ai.domain.model.Conversation;
import com.echoarchive.ai.domain.model.Message;
import com.echoarchive.ai.domain.port.AiAuthorizationPort;
import com.echoarchive.ai.domain.port.RagRetrievalPort.RetrievalFilter;
import com.echoarchive.ai.domain.service.AiConversationService;
import com.echoarchive.ai.domain.service.RagOrchestrator;
import com.echoarchive.search.domain.model.SearchMode;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ai/conversations")
public class AiConversationController {

    private final AiConversationService conversationService;
    private final RagOrchestrator ragOrchestrator;
    private final AiAuthorizationPort authorizationPort;

    public AiConversationController(
        AiConversationService conversationService,
        RagOrchestrator ragOrchestrator,
        AiAuthorizationPort authorizationPort
    ) {
        this.conversationService = conversationService;
        this.ragOrchestrator = ragOrchestrator;
        this.authorizationPort = authorizationPort;
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Conversation> createConversation(
        @CurrentUser UUID userId,
        Authentication authentication,
        @Valid @RequestBody(required = false) CreateConversationRequest request
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(authentication);
        CreateConversationRequest req = request == null ? new CreateConversationRequest(null, null, "en") : request;
        return ResponseEntity.ok(conversationService.createConversation(
            userId, req.organizationId(), req.title(), req.preferredLanguage(), admin
        ));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ConversationListResponse> listConversations(
        @CurrentUser UUID userId,
        @RequestParam(value = "q", required = false) String query,
        @RequestParam(value = "page", defaultValue = "0") int page,
        @RequestParam(value = "size", defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ConversationListResponse.from(
            conversationService.listConversations(userId, query, page, size)
        ));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Conversation> getConversation(
        @PathVariable UUID id,
        @CurrentUser UUID userId
    ) {
        return ResponseEntity.ok(conversationService.getOwnedConversation(id, userId));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Conversation> updateConversation(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        @Valid @RequestBody UpdateConversationRequest request
    ) {
        return ResponseEntity.ok(conversationService.renameConversation(id, userId, request.title(), request.status()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> deleteConversation(
        @PathVariable UUID id,
        @CurrentUser UUID userId
    ) {
        conversationService.deleteConversation(id, userId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Convenience atomic endpoint: creates a conversation if conversationId is null and answers the question.
     */
    @PostMapping("/ask")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AiAnswerResponse> askNewOrExistingConversation(
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyHeader,
        @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId,
        @Valid @RequestBody AskQuestionRequest request
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(authentication);
        String idemKey = request.idempotencyKey() != null ? request.idempotencyKey() : idempotencyHeader;
        var answer = ragOrchestrator.askQuestion(
            request.conversationId(), userId, admin, request.question(),
            request.responseLanguage(), toFilter(request), idemKey, correlationId
        );
        return ResponseEntity.ok(AiAnswerResponse.from(answer));
    }

    @PostMapping("/{id}/messages")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AiAnswerResponse> askInConversation(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyHeader,
        @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId,
        @Valid @RequestBody AskQuestionRequest request
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(authentication);
        String idemKey = request.idempotencyKey() != null ? request.idempotencyKey() : idempotencyHeader;
        var answer = ragOrchestrator.askQuestion(
            id, userId, admin, request.question(),
            request.responseLanguage(), toFilter(request), idemKey, correlationId
        );
        return ResponseEntity.ok(AiAnswerResponse.from(answer));
    }

    @GetMapping("/{id}/messages")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Message>> getMessages(
        @PathVariable UUID id,
        @CurrentUser UUID userId
    ) {
        return ResponseEntity.ok(conversationService.getMessages(id, userId));
    }

    private RetrievalFilter toFilter(AskQuestionRequest req) {
        SearchMode mode = req.retrievalMode() != null ? req.retrievalMode() : SearchMode.HYBRID;
        var f = req.filters();
        if (f == null) {
            return new RetrievalFilter(mode, List.of(), List.of(), List.of(), List.of(), List.of(), null, false);
        }
        return new RetrievalFilter(
            mode,
            f.languages(),
            f.categoryIds(),
            f.collectionIds(),
            f.historicalPeriodIds(),
            f.sourceTypes(),
            f.organizationId(),
            Boolean.TRUE.equals(f.verifiedOnly())
        );
    }
}
