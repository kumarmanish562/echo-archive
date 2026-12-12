package com.echoarchive.governance;

import com.echoarchive.governance.api.GovernanceController;
import com.echoarchive.governance.api.GovernanceExceptionHandler;
import com.echoarchive.governance.application.CulturalGovernanceService;
import com.echoarchive.governance.application.DataLifecycleService;
import com.echoarchive.governance.application.WorkerReliabilityAndBackupService;
import com.echoarchive.governance.domain.model.GovernanceModels.*;
import com.echoarchive.governance.domain.port.ResourceAuthorizationService;
import com.echoarchive.interoperability.domain.port.InteroperabilityAuthorizationPort;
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
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = GovernanceController.class)
@Import({
    SecurityConfig.class,
    WebMvcConfig.class,
    GovernanceExceptionHandler.class
})
@ActiveProfiles("test")
class GovernanceControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean private CulturalGovernanceService culturalGovernanceService;
    @MockBean private DataLifecycleService dataLifecycleService;
    @MockBean private WorkerReliabilityAndBackupService reliabilityService;
    @MockBean private ResourceAuthorizationService resourceAuth;
    @MockBean private InteroperabilityAuthorizationPort authorizationPort;
    @MockBean private JwtDecoder jwtDecoder;

    @Test
    void enforcesStrictSecurityHeadersAndAuthenticationBoundary() throws Exception {
        mockMvc.perform(get("/api/v1/governance/privacy/exports"))
            .andExpect(status().isUnauthorized())
            .andExpect(header().string("X-Frame-Options", "DENY"))
            .andExpect(header().string("X-Content-Type-Options", "nosniff"))
            .andExpect(header().string("Content-Security-Policy", "default-src 'self'; frame-ancestors 'none'; object-src 'none'; base-uri 'self'"));
    }

    @Test
    @WithMockUser(username = "00000000-0000-0000-0000-000000000031")
    void allowsPersonalDataExportAndReturnsProblemDetailWhenForbidden() throws Exception {
        UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000031");
        when(dataLifecycleService.exportPersonalData(any())).thenReturn(new UserDataExport(
            UUID.randomUUID(), userId, "COMPLETED", Map.of("profile", "ok"), 1, Instant.now().plusSeconds(3600), Instant.now()
        ));

        mockMvc.perform(post("/api/v1/governance/privacy/exports"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("COMPLETED"));

        when(reliabilityService.listUnresolvedDeadLetters(any(), anyBoolean()))
            .thenThrow(new AccessDeniedException("Platform or admin permission required"));

        mockMvc.perform(get("/api/v1/governance/reliability/dead-letters"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.title").value("Access Denied"));

        UUID orgId = UUID.randomUUID();
        UUID recId = UUID.randomUUID();
        when(culturalGovernanceService.submitRestrictionRequest(any(), anyBoolean(), any(), any(), any(), any()))
            .thenReturn(new CulturalRestrictionRequest(
                UUID.randomUUID(), orgId, recId, userId, "Sacred site details",
                RestrictionLevel.SACRED_RESTRICTED, RestrictionRequestStatus.SUBMITTED,
                null, null, null, Instant.now()
            ));

        mockMvc.perform(post("/api/v1/governance/restrictions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"organizationId\":\"" + orgId + "\",\"archiveRecordId\":\"" + recId + "\",\"concernSummary\":\"Sacred site details\",\"requestedRestrictionLevel\":\"SACRED_RESTRICTED\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.requestedRestrictionLevel").value("SACRED_RESTRICTED"));
    }
}
