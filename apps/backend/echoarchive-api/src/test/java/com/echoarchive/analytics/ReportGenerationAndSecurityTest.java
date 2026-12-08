package com.echoarchive.analytics;

import com.echoarchive.analytics.config.AnalyticsProperties;
import com.echoarchive.analytics.domain.model.AnalyticsEnums.*;
import com.echoarchive.analytics.domain.model.AnalyticsModels.*;
import com.echoarchive.analytics.domain.port.AnalyticsAuthorizationPort;
import com.echoarchive.analytics.domain.port.AnalyticsRepository;
import com.echoarchive.analytics.domain.port.ReportStoragePort;
import com.echoarchive.analytics.domain.service.AnalyticsQueryService;
import com.echoarchive.analytics.domain.service.MetricCalculationService;
import com.echoarchive.analytics.domain.service.ReportService;
import com.echoarchive.analytics.infrastructure.cache.InMemoryAnalyticsCache;
import com.echoarchive.analytics.infrastructure.export.CsvAnalyticsReportGenerator;
import com.echoarchive.analytics.infrastructure.export.PdfAnalyticsReportGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReportGenerationAndSecurityTest {

    private final AnalyticsProperties props = new AnalyticsProperties();

    @Test
    void csvGeneratorPreventsFormulaInjectionAndPdfGeneratorProducesValidHeader() {
        CsvAnalyticsReportGenerator csvGen = new CsvAnalyticsReportGenerator();
        PdfAnalyticsReportGenerator pdfGen = new PdfAnalyticsReportGenerator();

        ReportJob job = new ReportJob(
            UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
            AnalyticsScope.ORGANIZATION, ReportTemplate.ORGANIZATION_MONTHLY, ReportFormat.CSV,
            ReportJobStatus.GENERATING, Map.of(), 0, null, Instant.now(), null, Instant.now().plusSeconds(3600)
        );
        List<ReportPayloadRow> rows = List.of(
            new ReportPayloadRow("Archive", "archive.total", "=CMD('calc')", "+125", "-dangerous")
        );

        GeneratedReport csv = csvGen.generate(job, rows);
        String text = new String(csv.bytes(), StandardCharsets.UTF_8);
        assertTrue(text.contains("\"'=CMD('calc')\""));
        assertTrue(text.contains("\"'+125\""));
        assertTrue(text.contains("\"'-dangerous\""));

        GeneratedReport pdf = pdfGen.generate(job, rows);
        String pdfText = new String(pdf.bytes(), StandardCharsets.US_ASCII);
        assertTrue(pdfText.startsWith("%PDF-1.4"));
        assertTrue(pdfText.trim().endsWith("%%EOF"));
    }

    @Test
    void enforcesCrossOrgIsolationAndBlocksExpiredReportDownloads() {
        AnalyticsRepository repo = mock(AnalyticsRepository.class);
        AnalyticsAuthorizationPort auth = mock(AnalyticsAuthorizationPort.class);
        ReportStoragePort storage = mock(ReportStoragePort.class);
        MetricCalculationService calc = new MetricCalculationService();
        InMemoryAnalyticsCache cache = new InMemoryAnalyticsCache(props);
        AnalyticsQueryService queryService = new AnalyticsQueryService(repo, auth, calc, cache, props, null);
        ReportService reportService = new ReportService(
            repo, queryService, auth, storage,
            List.of(new CsvAnalyticsReportGenerator(), new PdfAnalyticsReportGenerator()),
            props, null
        );

        UUID userOrgA = UUID.randomUUID();
        UUID orgB = UUID.randomUUID();
        UUID reportId = UUID.randomUUID();

        ReportJob orgBReport = new ReportJob(
            reportId, orgB, UUID.randomUUID(), AnalyticsScope.ORGANIZATION,
            ReportTemplate.COLLECTION_PRESERVATION, ReportFormat.CSV,
            ReportJobStatus.COMPLETED, Map.of(), 5, null,
            Instant.now().minusSeconds(600), Instant.now().minusSeconds(590), Instant.now().plusSeconds(3600)
        );
        when(repo.findReportJobById(reportId)).thenReturn(Optional.of(orgBReport));
        doThrow(new AccessDeniedException("Active membership in organization required"))
            .when(auth).assertReportDownloadAuthorized(userOrgA, orgBReport, false);

        assertThrows(AccessDeniedException.class, () -> reportService.downloadReport(userOrgA, reportId, false));

        // Expired report blocked even for authorized owner
        UUID orgA = UUID.randomUUID();
        ReportJob expiredJob = new ReportJob(
            reportId, orgA, userOrgA, AnalyticsScope.ORGANIZATION,
            ReportTemplate.COLLECTION_PRESERVATION, ReportFormat.CSV,
            ReportJobStatus.EXPIRED, Map.of(), 5, null,
            Instant.now().minusSeconds(9000), Instant.now().minusSeconds(8900), Instant.now().minusSeconds(10)
        );
        when(repo.findReportJobById(reportId)).thenReturn(Optional.of(expiredJob));
        doNothing().when(auth).assertReportDownloadAuthorized(userOrgA, expiredJob, false);

        assertThrows(com.echoarchive.analytics.domain.model.AnalyticsEnums.AnalyticsConflictException.class,
            () -> reportService.downloadReport(userOrgA, reportId, false));
    }

    @Test
    void tenantScopedCacheDoesNotMixOrganizationMetrics() {
        AnalyticsRepository repo = mock(AnalyticsRepository.class);
        AnalyticsAuthorizationPort auth = mock(AnalyticsAuthorizationPort.class);
        InMemoryAnalyticsCache cache = new InMemoryAnalyticsCache(props);
        AnalyticsQueryService queryService = new AnalyticsQueryService(repo, auth, new MetricCalculationService(), cache, props, null);

        UUID user = UUID.randomUUID();
        UUID orgA = UUID.randomUUID();
        UUID orgB = UUID.randomUUID();
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 2, 1);

        when(repo.queryArchiveAnalytics(argThat(f -> f != null && orgA.equals(f.organizationId())), eq(true)))
            .thenReturn(new ArchiveAnalyticsMetrics(new AnalyticsPeriod(from, to, "UTC"), Instant.now(), 100, 80, 5, 80, 0, 0, 60, 10, 4, 80.0, 12.0, 10.0, List.of(), List.of(), List.of()));
        when(repo.queryArchiveAnalytics(argThat(f -> f != null && orgB.equals(f.organizationId())), eq(true)))
            .thenReturn(new ArchiveAnalyticsMetrics(new AnalyticsPeriod(from, to, "UTC"), Instant.now(), 12, 3, 1, 3, 0, 0, 2, 1, 1, 25.0, 5.0, null, List.of(), List.of(), List.of()));

        assertEquals(100, queryService.getOrganizationArchive(user, true, new AnalyticsFilter(orgA, from, to, null, null, null, null, null, null, "UTC")).totalRecords());
        assertEquals(12, queryService.getOrganizationArchive(user, true, new AnalyticsFilter(orgB, from, to, null, null, null, null, null, null, "UTC")).totalRecords());
    }
}
