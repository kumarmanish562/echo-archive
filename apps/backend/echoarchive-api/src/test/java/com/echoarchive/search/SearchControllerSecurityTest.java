package com.echoarchive.search;

import com.echoarchive.search.api.SearchAdminController;
import com.echoarchive.search.api.SearchController;
import com.echoarchive.search.api.SearchExceptionHandler;
import com.echoarchive.search.domain.model.*;
import com.echoarchive.search.domain.repository.IndexingJobRepository;
import com.echoarchive.search.domain.repository.SearchIndexRepository;
import com.echoarchive.search.domain.repository.SearchSourcePolicyRepository;
import com.echoarchive.search.domain.service.HybridSearchService;
import com.echoarchive.search.domain.service.IndexingJobOrchestrator;
import com.echoarchive.search.domain.service.SearchAuthorizationService;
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

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {SearchController.class, SearchAdminController.class})
@Import({SecurityConfig.class, WebMvcConfig.class, SearchExceptionHandler.class})
@ActiveProfiles("test")
class SearchControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private HybridSearchService searchService;

    @MockBean
    private SearchAuthorizationService authorizationService;

    @MockBean
    private IndexingJobOrchestrator orchestrator;

    @MockBean
    private IndexingJobRepository jobRepository;

    @MockBean
    private SearchIndexRepository indexRepository;

    @MockBean
    private SearchSourcePolicyRepository policyRepository;

    @MockBean
    private JwtDecoder springJwtDecoder;

    @Test
    void searchEndpointsRejectUnauthenticatedRequests() throws Exception {
        mockMvc.perform(post("/api/v1/search")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"query\":\"folklore\"}"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/search/chunks/" + UUID.randomUUID()))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "11111111-1111-1111-1111-111111111111")
    void searchDefaultsToHybridModeAndReturnsResults() throws Exception {
        when(searchService.search(any(), any(), anyBoolean())).thenAnswer(inv -> {
            SearchQuery sq = inv.getArgument(0);
            return new SearchResultPage(
                sq.query(), sq.mode(), UUID.randomUUID(), 1, "nomic-embed-text",
                1, 1, 0, 20, 12, List.of()
            );
        });

        mockMvc.perform(post("/api/v1/search")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"query\":\"Dhokra metal craft\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.mode").value("HYBRID"))
            .andExpect(jsonPath("$.query").value("Dhokra metal craft"));
    }

    @Test
    @WithMockUser(username = "22222222-2222-2222-2222-222222222222")
    void directChunkAccessDeniesUnauthorizedOrRevokedUsers() throws Exception {
        UUID chunkId = UUID.randomUUID();
        when(authorizationService.getAuthorizedChunk(eq(chunkId), any(), eq(false)))
            .thenThrow(new AccessDeniedException("User is not authorized to access chunk " + chunkId));

        mockMvc.perform(get("/api/v1/search/chunks/" + chunkId))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error").value("FORBIDDEN"));
    }

    @Test
    @WithMockUser(username = "22222222-2222-2222-2222-222222222222")
    void directSourceAccessDeniesUnauthorizedUsers() throws Exception {
        UUID sourceId = UUID.randomUUID();
        when(authorizationService.getAuthorizedSourceChunks(eq(KnowledgeSourceType.ARCHIVE_DESCRIPTION), eq(sourceId), any(), eq(false)))
            .thenThrow(new AccessDeniedException("Denied"));

        mockMvc.perform(get("/api/v1/search/sources/ARCHIVE_DESCRIPTION/" + sourceId))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "22222222-2222-2222-2222-222222222222")
    void nonAdminCannotTriggerGlobalReindex() throws Exception {
        doThrow(new AccessDeniedException("Platform administrator role required"))
            .when(authorizationService).assertCanAdministerSearch(any(), eq(null), eq(false));

        mockMvc.perform(post("/api/v1/search/admin/reindex")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"autoActivate\":true}"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "11111111-1111-1111-1111-111111111111")
    void rejectsOversizedQueryWithBadRequest() throws Exception {
        String tooLong = "a".repeat(501);
        mockMvc.perform(post("/api/v1/search")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"query\":\"" + tooLong + "\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }
}
