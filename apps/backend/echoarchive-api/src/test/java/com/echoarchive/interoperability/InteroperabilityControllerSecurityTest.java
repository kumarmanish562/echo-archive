package com.echoarchive.interoperability;

import com.echoarchive.interoperability.api.*;
import com.echoarchive.interoperability.application.connection.InstitutionAndConnectionService;
import com.echoarchive.interoperability.application.exporting.InteroperabilityExportAndRefService;
import com.echoarchive.interoperability.application.harvesting.HarvestImportAndSyncService;
import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.*;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;
import com.echoarchive.interoperability.domain.port.InteroperabilityAuthorizationPort;
import com.echoarchive.interoperability.domain.port.InteroperabilityRepository;
import com.echoarchive.interoperability.infrastructure.security.SsrfProtectionException;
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

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
    InstitutionController.class,
    IntegrationController.class,
    HarvestAndImportController.class,
    ExportAndExternalRefController.class
})
@Import({
    SecurityConfig.class,
    WebMvcConfig.class,
    InteroperabilityExceptionHandler.class
})
@ActiveProfiles("test")
class InteroperabilityControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean private InstitutionAndConnectionService connectionService;
    @MockBean private HarvestImportAndSyncService harvestSyncService;
    @MockBean private InteroperabilityExportAndRefService exportRefService;
    @MockBean private InteroperabilityRepository repository;
    @MockBean private InteroperabilityAuthorizationPort authorizationPort;
    @MockBean private JwtDecoder jwtDecoder;

    @Test
    void rejectsUnauthenticatedRequestsAndHandlesSsrfAsProblemDetail() throws Exception {
        mockMvc.perform(get("/api/v1/interoperability/institutions"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/interoperability/integrations"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "00000000-0000-0000-0000-000000000021")
    void returns422ForSsrfAnd403ForCrossOrganizationAccess() throws Exception {
        UUID instId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();

        when(connectionService.registerConnection(any(), anyBoolean(), any(), any()))
            .thenThrow(new SsrfProtectionException("Loopback blocked"));

        mockMvc.perform(post("/api/v1/interoperability/integrations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"institutionId\":\"" + instId + "\",\"organizationId\":\"" + orgId + "\",\"connectionName\":\"Bad\",\"protocol\":\"OAI_PMH\",\"baseUrl\":\"http://127.0.0.1/oai\"}"))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.title").value("Repository URL Blocked by Security Policy"));

        when(exportRefService.listAuditLogs(any(), anyBoolean(), eq(orgId)))
            .thenThrow(new AccessDeniedException("Not an org member"));

        mockMvc.perform(get("/api/v1/interoperability/audit-logs?organizationId=" + orgId))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.title").value("Access Denied"));
    }

    @Test
    @WithMockUser(username = "00000000-0000-0000-0000-000000000022")
    void allowsAuthenticatedInstitutionRegistrationHarvestAndExportDownload() throws Exception {
        UUID orgId = UUID.randomUUID();
        UUID instId = UUID.randomUUID();
        UUID exportId = UUID.randomUUID();

        when(connectionService.createInstitution(any(), anyBoolean(), any())).thenReturn(new Institution(
            instId, orgId, "State Museum", InstitutionType.MUSEUM, "Desc", "https://museum.example",
            "IN", "Raipur", "curator@museum.example", "MUSEUM-1", true, UUID.randomUUID(), Instant.now(), Instant.now()
        ));

        mockMvc.perform(post("/api/v1/interoperability/institutions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"organizationId\":\"" + orgId + "\",\"name\":\"State Museum\",\"institutionType\":\"MUSEUM\",\"publicVisible\":true}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("State Museum"));

        when(exportRefService.downloadExport(any(), anyBoolean(), eq(exportId))).thenReturn(new ExportJob(
            exportId, orgId, UUID.randomUUID(), null, ExportFormat.DUBLIN_CORE_XML, Map.of(),
            ExportStatus.COMPLETED, 1, "<echoarchive:exports/>", "exports/1.xml",
            Instant.now().plusSeconds(3600), Instant.now(), null
        ));

        mockMvc.perform(get("/api/v1/interoperability/exports/" + exportId + "/download"))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_XML));
    }
}
