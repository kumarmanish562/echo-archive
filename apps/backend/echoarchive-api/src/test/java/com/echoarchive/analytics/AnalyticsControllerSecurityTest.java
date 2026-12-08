package com.echoarchive.analytics;

import com.echoarchive.analytics.api.*;
import com.echoarchive.analytics.domain.model.AnalyticsEnums.*;
import com.echoarchive.analytics.domain.model.AnalyticsModels.*;
import com.echoarchive.analytics.domain.port.AnalyticsAuthorizationPort;
import com.echoarchive.analytics.domain.service.AnalyticsAggregationService;
import com.echoarchive.analytics.domain.service.AnalyticsEventService;
import com.echoarchive.analytics.domain.service.AnalyticsQueryService;
import com.echoarchive.analytics.domain.service.ReportService;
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

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
    OrganizationAnalyticsController.class,
    PlatformAnalyticsController.class,
    PublicAnalyticsController.class,
    ReportController.class,
    AnalyticsEventController.class
})
@Import({
    SecurityConfig.class,
    WebMvcConfig.class,
    AnalyticsExceptionHandler.class
})
@ActiveProfiles("test")
class AnalyticsControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AnalyticsQueryService queryService;

    @MockBean
    private AnalyticsAggregationService aggregationService;

    @MockBean
    private AnalyticsEventService eventService;

    @MockBean
    private ReportService reportService;

    @MockBean
    private AnalyticsAuthorizationPort authorizationPort;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    void unauthenticatedRequestsReturn401() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/public/overview"))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/analytics/organization/overview").param("organizationId", UUID.randomUUID().toString()))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "00000000-0000-0000-0000-000000000021")
    void enforcesCrossOrgAccessAndReturnsSuppressedPublicStats() throws Exception {
        UUID orgB = UUID.randomUUID();
        when(queryService.getOrganizationArchive(any(), anyBoolean(), any()))
            .thenThrow(new AccessDeniedException("Active membership in organization required"));

        mockMvc.perform(get("/api/v1/analytics/organization/archive")
                .param("organizationId", orgB.toString()))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.title").value("Access Denied"));

        when(queryService.getPublicOverview(any(), anyBoolean(), any(), any(), any()))
            .thenReturn(new PublicOverviewMetrics(
                new AnalyticsPeriod(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 1), "UTC"),
                Instant.now(), 25, 3, 2, 1,
                List.of(new DimensionCount("FOLKLORE", "Folklore", 25L, false, null)),
                List.of(new DimensionCount("hne", "Chhattisgarhi", 25L, false, null)),
                List.of(new DimensionCount("sensitive-area", "Sensitive Area", null, true, "Suppressed (< 5 records)")),
                List.of()
            ));

        mockMvc.perform(get("/api/v1/analytics/public/overview"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.publicPublishedRecords").value(25))
            .andExpect(jsonPath("$.byRegion[0].suppressed").value(true));
    }

    @Test
    @WithMockUser(username = "00000000-0000-0000-0000-000000000021")
    void downloadsAuthorizedReportWithChecksumAndRejectsUnauthorizedAggregation() throws Exception {
        UUID reportId = UUID.randomUUID();
        byte[] csvBytes = "section,metric_key\r\nArchive,archive.total\r\n".getBytes(StandardCharsets.UTF_8);
        when(reportService.downloadReport(any(), eq(reportId), anyBoolean()))
            .thenReturn(new ReportFile(
                UUID.randomUUID(), reportId, "report.csv", "text/csv; charset=utf-8",
                csvBytes.length, "abc123sha", "DB_INLINE", "key", csvBytes, Instant.now(), Instant.now().plusSeconds(3600)
            ));

        mockMvc.perform(get("/api/v1/analytics/reports/" + reportId + "/download"))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Report-Sha256", "abc123sha"))
            .andExpect(content().contentType("text/csv;charset=utf-8"));

        when(aggregationService.runAggregation(any(), any(), any(), any(), eq(false)))
            .thenThrow(new AccessDeniedException("Only platform operators may trigger global analytics aggregation"));

        mockMvc.perform(post("/api/v1/analytics/admin/aggregations/run"))
            .andExpect(status().isForbidden());
    }
}
