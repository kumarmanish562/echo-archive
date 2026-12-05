package com.echoarchive.ai.api;

import com.echoarchive.ai.api.dto.AiAnswerResponse;
import com.echoarchive.ai.domain.model.Citation;
import com.echoarchive.ai.domain.port.AiAuthorizationPort;
import com.echoarchive.ai.domain.service.AiConversationService;
import com.echoarchive.ai.domain.service.RagOrchestrator;
import com.echoarchive.search.api.dto.ChunkDetailResponse;
import com.echoarchive.shared.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ai")
public class AiMessageController {

    private final AiConversationService conversationService;
    private final RagOrchestrator ragOrchestrator;
    private final AiAuthorizationPort authorizationPort;

    public AiMessageController(
        AiConversationService conversationService,
        RagOrchestrator ragOrchestrator,
        AiAuthorizationPort authorizationPort
    ) {
        this.conversationService = conversationService;
        this.ragOrchestrator = ragOrchestrator;
        this.authorizationPort = authorizationPort;
    }

    @GetMapping("/messages/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AiAnswerResponse> getAnswerDetail(
        @PathVariable UUID id,
        @CurrentUser UUID userId
    ) {
        return ResponseEntity.ok(AiAnswerResponse.from(conversationService.getMessageAnswerDetail(id, userId)));
    }

    @GetMapping("/messages/{id}/citations")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Citation>> getMessageCitations(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(authentication);
        return ResponseEntity.ok(conversationService.getMessageCitations(id, userId, admin));
    }

    @GetMapping("/citations/{id}/source")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AuthorizedSourceResponse> resolveCitationSource(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(authentication);
        var resolved = conversationService.resolveAuthorizedCitationSource(id, userId, admin);
        return ResponseEntity.ok(new AuthorizedSourceResponse(
            resolved.citation(),
            resolved.chunks().stream().map(ChunkDetailResponse::from).toList()
        ));
    }

    @PostMapping("/messages/{id}/regenerate")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AiAnswerResponse> regenerateAnswer(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId
    ) {
        boolean admin = authorizationPort.isPlatformAdmin(authentication);
        return ResponseEntity.ok(AiAnswerResponse.from(
            ragOrchestrator.regenerateMessage(id, userId, admin, correlationId)
        ));
    }

    public record AuthorizedSourceResponse(Citation citation, List<ChunkDetailResponse> chunks) {}
}
