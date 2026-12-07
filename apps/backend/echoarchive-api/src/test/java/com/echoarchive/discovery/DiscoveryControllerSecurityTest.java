package com.echoarchive.discovery;

import com.echoarchive.discovery.api.*;
import com.echoarchive.discovery.domain.model.DiscoveryEnums.*;
import com.echoarchive.discovery.domain.model.GeographicModels.GeoJsonFeature;
import com.echoarchive.discovery.domain.model.GeographicModels.GeoJsonFeatureCollection;
import com.echoarchive.discovery.domain.model.TimelineAndRelationshipModels.SavedDiscoveryView;
import com.echoarchive.discovery.domain.model.TimelineAndRelationshipModels.TimelineEntry;
import com.echoarchive.discovery.domain.port.DiscoveryAuthorizationPort;
import com.echoarchive.discovery.domain.service.*;
import com.echoarchive.shared.config.SecurityConfig;
import com.echoarchive.shared.config.WebMvcConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
    GeographicDiscoveryController.class,
    RegionalDiscoveryController.class,
    TimelineDiscoveryController.class,
    CulturalRelationshipController.class,
    CombinedDiscoveryController.class
})
@Import({
    SecurityConfig.class,
    WebMvcConfig.class,
    DiscoveryExceptionHandler.class
})
@ActiveProfiles("test")
class DiscoveryControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GeographicDiscoveryService geographicService;

    @MockBean
    private TimelineDiscoveryService timelineService;

    @MockBean
    private CulturalRelationshipService relationshipService;

    @MockBean
    private CombinedDiscoveryService combinedService;

    @MockBean
    private DiscoveryAuthorizationPort authorizationPort;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    void unauthenticatedRequestsReturn401() throws Exception {
        mockMvc.perform(get("/api/v1/discovery/map"))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/discovery/timeline"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "00000000-0000-0000-0000-000000000011")
    void mapEndpointReturnsAuthorizedGeoJsonAndInvalidBboxReturnsProblemDetail() throws Exception {
        var collection = GeoJsonFeatureCollection.of(
            List.of(GeoJsonFeature.point(81.6296, 21.2514, Map.of("title", "Chhattisgarh Oral History", "locationPrecision", "DISTRICT"))),
            Map.of("renderedMarkers", 1)
        );
        when(geographicService.getMapFeatures(any(), anyBoolean(), eq(80.0), eq(20.0), eq(83.0), eq(23.0), any(), any(), any(), any(), any(), any()))
            .thenReturn(collection);

        mockMvc.perform(get("/api/v1/discovery/map")
                .param("west", "80.0")
                .param("south", "20.0")
                .param("east", "83.0")
                .param("north", "23.0"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.type").value("FeatureCollection"))
            .andExpect(jsonPath("$.features[0].geometry.coordinates[0]").value(81.6296));

        when(geographicService.getMapFeatures(any(), anyBoolean(), eq(200.0), eq(20.0), eq(83.0), eq(23.0), any(), any(), any(), any(), any(), any()))
            .thenThrow(new IllegalArgumentException("Longitude must be within [-180.0, 180.0]"));

        mockMvc.perform(get("/api/v1/discovery/map")
                .param("west", "200.0")
                .param("south", "20.0")
                .param("east", "83.0")
                .param("north", "23.0"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Invalid Request"));
    }

    @Test
    @WithMockUser(username = "00000000-0000-0000-0000-000000000011")
    void timelineAndSavedViewAuthorizationEnforced() throws Exception {
        UUID recordId = UUID.randomUUID();
        when(timelineService.queryTimeline(any(), anyBoolean(), eq(1800), eq(1950), any(), any(), any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
            .thenReturn(List.of(new TimelineEntry(
                UUID.randomUUID(), recordId, "Harvest Song", UUID.randomUUID(), null,
                "Folklore", "hne", "Oral Tradition", "Approximate period",
                DateType.PRACTICE_PERIOD, DatePrecision.APPROXIMATE,
                null, null, null, null, 1850, 1850.0,
                CalendarSystem.GREGORIAN, "Around 1850", null, "Pre-British Era",
                "Oral recollection", ReviewStatus.PARTIALLY_SUPPORTED, false, Map.of(),
                null, "Chhattisgarh", null, null, true
            )));

        mockMvc.perform(get("/api/v1/discovery/timeline")
                .param("fromYear", "1800")
                .param("toYear", "1950"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].datePrecision").value("APPROXIMATE"))
            .andExpect(jsonPath("$[0].locationRestricted").value(true));

        UUID viewId = UUID.randomUUID();
        when(combinedService.updateSavedView(any(), eq(viewId), any(), any(), any(), any()))
            .thenThrow(new AccessDeniedException("Cannot update another user's saved view"));

        mockMvc.perform(patch("/api/v1/discovery/saved-views/" + viewId)
                .contentType("application/json")
                .content("{\"name\":\"Updated\"}"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.title").value("Access Denied"));

        when(combinedService.listSavedViews(any()))
            .thenReturn(List.of(new SavedDiscoveryView(viewId, UUID.randomUUID(), "Chhattisgarh 19th C", null, Map.of(), Map.of(), Instant.now(), Instant.now())));
        mockMvc.perform(get("/api/v1/discovery/saved-views"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value("Chhattisgarh 19th C"));
    }
}
