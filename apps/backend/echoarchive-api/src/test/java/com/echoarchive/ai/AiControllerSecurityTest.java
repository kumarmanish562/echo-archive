package com.echoarchive.ai;

import com.echoarchive.ai.api.*;
import com.echoarchive.ai.config.AiProperties;
import com.echoarchive.ai.domain.model.*;
import com.echoarchive.ai.domain.port.AiAuthorizationPort;
import com.echoarchive.ai.domain.port.AiRepository;
import com.echoarchive.ai.domain.port.LlmProvider;
import com.echoarchive.ai.domain.port.LlmProviderMetadata;
import com.echoarchive.ai.domain.service.AiConversationService;
import com.echoarchive.ai.domain.service.RagOrchestrator;
import com.echoarchive.ai.infrastructure.evaluation.RagEvaluationService;
import com.echoarchive.ai.infrastructure.llm.LlmProviderRegistry;
import com.echoarchive.ai.infrastructure.llm.SensitiveDataRedactor;
import com.echoarchive.shared.config.SecurityConfig;
import com.echoarchive.shared.config.WebMvcConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.*;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
    AiConversationController.class,
    AiMessageController.class,
    AiFeedbackController.class,
    AiAdminController.class
})
@Import({
    SecurityConfig.class,
    WebMvcConfig.class,
    AiExceptionHandler.class,
    SensitiveDataRedactor.class,
    AiProperties.class
})
@ActiveProfiles("test")
class AiControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AiConversationService conversationService;

    @MockBean
    private RagOrchestrator ragOrchestrator;

    @MockBean
    private AiAuthorizationPort authorizationPort;

    @MockBean
    private LlmProviderRegistry providerRegistry;

    @MockBean
    private AiRepository repository;

    @MockBean
    private RagEvaluationService evaluationService;

    @MockBean
    private JwtDecoder springJwtDecoder;

    @Test
    void rejectsUnauthenticatedRequests() throws Exception {
        mockMvc.perform(post("/api/v1/ai/conversations/ask")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"Explain Hareli\"}"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/admin/ai/health"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "11111111-1111-1111-1111-111111111111")
    void validatesBlankQuestionWithProblemDetail() throws Exception {
        mockMvc.perform(post("/api/v1/ai/conversations/ask")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"   \"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Validation Error"))
            .andExpect(jsonPath("$.correlationId").exists());
    }

    @Test
    @WithMockUser(username = "11111111-1111-1111-1111-111111111111")
    void mapsRateLimitAndProviderTimeoutToRfc9457ProblemDetails() throws Exception {
        doThrow(new TooManyRequestsException("Rate limit exceeded"))
            .when(ragOrchestrator).askQuestion(any(), any(), anyBoolean(), any(), any(), any(), any(), any());

        mockMvc.perform(post("/api/v1/ai/conversations/ask")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"Explain Dhokra craft\"}"))
            .andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.title").value("Rate Limit Exceeded"));

        doThrow(new AiProviderException("PROVIDER_TIMEOUT", "Local LLM timed out", true))
            .when(ragOrchestrator).askQuestion(any(), any(), anyBoolean(), any(), any(), any(), any(), any());

        mockMvc.perform(post("/api/v1/ai/conversations/ask")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"Explain Dhokra craft\"}"))
            .andExpect(status().isGatewayTimeout())
            .andExpect(jsonPath("$.errorCode").value("PROVIDER_TIMEOUT"));
    }

    @Test
    @WithMockUser(username = "22222222-2222-2222-2222-222222222222")
    void enforcesCrossUserConversationOwnershipAndNonAdminDenial() throws Exception {
        UUID otherConv = UUID.randomUUID();
        when(conversationService.getOwnedConversation(eq(otherConv), any()))
            .thenThrow(new AiResourceNotFoundException("Conversation not found"));

        mockMvc.perform(get("/api/v1/ai/conversations/" + otherConv))
            .andExpect(status().isNotFound());

        doThrow(new AccessDeniedException("User lacks AI administration permission"))
            .when(authorizationPort).assertCanAdministerAi(any(), any(), anyBoolean());

        mockMvc.perform(get("/api/v1/admin/ai/health"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "11111111-1111-1111-1111-111111111111", authorities = {"PLATFORM_ADMIN"})
    void adminConfigurationExposesSafeStatusWithoutSecretsOrPrompts() throws Exception {
        LlmProvider mockProvider = mock(LlmProvider.class);
        when(mockProvider.metadata()).thenReturn(new LlmProviderMetadata("mock-local", "echoarchive-deterministic-v1", true, false, true, 6000, Set.of("en", "hi")));
        when(providerRegistry.activeProvider()).thenReturn(mockProvider);
        when(providerRegistry.healthSnapshot()).thenReturn(Map.of("mock-local", true));

        mockMvc.perform(get("/api/v1/admin/ai/configuration"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.provider").value("mock-local"))
            .andExpect(jsonPath("$.systemPrompt").doesNotExist())
            .andExpect(jsonPath("$.apiKey").doesNotExist());

        mockMvc.perform(get("/api/v1/admin/ai/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.activeProvider").value("mock-local"));
    }

    @Test
    @WithMockUser(username = "11111111-1111-1111-1111-111111111111")
    void submitsFeedbackSuccessfully() throws Exception {
        UUID msgId = UUID.randomUUID();
        when(conversationService.submitFeedback(eq(msgId), any(), eq(AiFeedback.Rating.HELPFUL), any(), any()))
            .thenReturn(new AiFeedback(UUID.randomUUID(), msgId, UUID.randomUUID(), AiFeedback.Rating.HELPFUL, "accurate", "Great citations", Instant.now()));

        mockMvc.perform(post("/api/v1/ai/messages/" + msgId + "/feedback")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"rating\":\"HELPFUL\",\"reason\":\"accurate\",\"comment\":\"Great citations\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rating").value("HELPFUL"));
    }
}
