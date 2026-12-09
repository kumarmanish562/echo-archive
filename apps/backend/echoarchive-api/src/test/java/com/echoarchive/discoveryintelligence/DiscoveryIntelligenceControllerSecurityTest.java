package com.echoarchive.discoveryintelligence;

import com.echoarchive.discoveryintelligence.api.*;
import com.echoarchive.discoveryintelligence.application.graph.KnowledgeGraphTraversalService;
import com.echoarchive.discoveryintelligence.application.graph.RelationshipGovernanceService;
import com.echoarchive.discoveryintelligence.application.pathway.ResearchPathwayService;
import com.echoarchive.discoveryintelligence.application.personalization.DiscoveryProfileService;
import com.echoarchive.discoveryintelligence.application.recommendation.RecommendationService;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceEnums.*;
import com.echoarchive.discoveryintelligence.domain.model.DiscoveryIntelligenceModels.*;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceAuthorizationPort;
import com.echoarchive.discoveryintelligence.domain.port.DiscoveryIntelligenceRepository;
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
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
    DiscoveryRecommendationController.class,
    KnowledgeGraphRelationshipController.class,
    DiscoveryProfileController.class,
    ResearchPathwayController.class
})
@Import({
    SecurityConfig.class,
    WebMvcConfig.class,
    DiscoveryIntelligenceExceptionHandler.class
})
@ActiveProfiles("test")
class DiscoveryIntelligenceControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean private RecommendationService recommendationService;
    @MockBean private DiscoveryProfileService profileService;
    @MockBean private KnowledgeGraphTraversalService traversalService;
    @MockBean private RelationshipGovernanceService relationshipService;
    @MockBean private ResearchPathwayService pathwayService;
    @MockBean private DiscoveryIntelligenceAuthorizationPort authorizationPort;
    @MockBean private DiscoveryIntelligenceRepository repository;
    @MockBean private JwtDecoder jwtDecoder;

    @Test
    void allowsAnonymousPublicDiscoveryHomeAndBlocksPrivateEndpointsWhenUnauthenticated() throws Exception {
        when(recommendationService.getDiscoveryHome(isNull(), eq(false), isNull()))
            .thenReturn(new DiscoveryHomeResponse(
                DiscoveryProfile.defaultFor(null), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of()
            ));

        mockMvc.perform(get("/api/v1/discovery-intelligence/public/home"))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/discovery-intelligence/profile"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/discovery-intelligence/pathways"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "00000000-0000-0000-0000-000000000011")
    void enforcesProblemDetailForbiddenWhenAdminOrGraphAccessDenied() throws Exception {
        UUID recordId = UUID.randomUUID();
        doThrow(new AccessDeniedException("Missing admin permission"))
            .when(authorizationPort).assertPermission(any(), isNull(), eq("discovery_intelligence.admin.manage"), anyBoolean());
        when(traversalService.exploreGraph(any(), anyBoolean(), eq(recordId), anyInt(), any(), any(), any()))
            .thenThrow(new AccessDeniedException("Forbidden record"));

        mockMvc.perform(get("/api/v1/discovery-intelligence/admin/metrics"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.title").value("Access Denied"));

        mockMvc.perform(get("/api/v1/discovery-intelligence/graph/" + recordId))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "00000000-0000-0000-0000-000000000012")
    void allowsAuthenticatedRecommendationsProfileAndPathways() throws Exception {
        when(recommendationService.recommend(any())).thenReturn(new RecommendationResponse(
            UUID.randomUUID(), RecommendationCategory.PERSONALIZED, true, false,
            "default-v1", 12L, 2, List.of(), null
        ));
        when(profileService.getProfile(any(), anyBoolean()))
            .thenReturn(DiscoveryProfile.defaultFor(UUID.fromString("00000000-0000-0000-0000-000000000012")));

        mockMvc.perform(post("/api/v1/discovery-intelligence/recommendations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"queryText\":\"harvest folk song\",\"crossLanguage\":true,\"limit\":5}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rankingModelName").value("default-v1"));

        mockMvc.perform(get("/api/v1/discovery-intelligence/profile"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.preferredDiscoveryMode").value("HYBRID"));

        UUID pathwayId = UUID.randomUUID();
        when(pathwayService.getAuthorizedPathway(any(), anyBoolean(), eq(pathwayId))).thenReturn(
            new ResearchPathway(pathwayId, UUID.randomUUID(), UUID.randomUUID(), "Test Pathway", null,
                UUID.randomUUID(), PathwayVisibility.PUBLIC, null, List.of(), List.of(), Instant.now(), Instant.now())
        );

        mockMvc.perform(get("/api/v1/discovery-intelligence/pathways/" + pathwayId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("Test Pathway"));
    }
}
