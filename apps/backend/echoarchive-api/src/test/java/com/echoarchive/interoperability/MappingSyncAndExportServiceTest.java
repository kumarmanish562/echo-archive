package com.echoarchive.interoperability;

import com.echoarchive.archive.domain.model.ArchiveRecord;
import com.echoarchive.archive.domain.repository.ArchiveRecordRepository;
import com.echoarchive.archive.domain.repository.TaxonomyRepository;
import com.echoarchive.archive.domain.service.ArchiveRecordService;
import com.echoarchive.interoperability.application.connection.InstitutionAndConnectionService;
import com.echoarchive.interoperability.application.exporting.InteroperabilityExportAndRefService;
import com.echoarchive.interoperability.application.exporting.MetadataExportService;
import com.echoarchive.interoperability.application.harvesting.HarvestImportAndSyncService;
import com.echoarchive.interoperability.application.mapping.MetadataMappingEngine;
import com.echoarchive.interoperability.config.InteroperabilityProperties;
import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.*;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;
import com.echoarchive.interoperability.domain.port.InteroperabilityAuthorizationPort;
import com.echoarchive.interoperability.domain.port.InteroperabilityRepository;
import com.echoarchive.interoperability.domain.port.RepositoryAdapter;
import com.echoarchive.interoperability.infrastructure.iiif.IiifRepositoryAdapter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MappingSyncAndExportServiceTest {

    @Test
    void preservesUnknownFieldsPrecisionAndLanguageAndDetectsSyncConflictsWithoutSilentOverwrite() {
        MetadataMappingEngine mappingEngine = new MetadataMappingEngine();
        HarvestedItem item = new HarvestedItem(
            "oai:ex:1", "oai_dc", "<record/>", false, "2026-10-01", "https://repo.example/1",
            Map.of("title", "Harvest Ballad", "language", "Chhattisgarhi", "date", "circa 1850"),
            Map.of("shelfMark", "MS-B2"),
            null, "Example University"
        );
        var mapped = mappingEngine.normalizeAndMap(item, "en", null);
        assertEquals("hne", mapped.normalizedMetadata().get("language"));
        assertEquals("APPROXIMATE", mapped.normalizedMetadata().get("datePrecision"));
        assertEquals("MS-B2", mapped.unknownFields().get("shelfMark"));
        assertTrue(mapped.validationWarnings().stream().anyMatch(w -> w.contains("No explicit rights")));

        InteroperabilityRepository repo = mock(InteroperabilityRepository.class);
        InteroperabilityAuthorizationPort auth = mock(InteroperabilityAuthorizationPort.class);
        InstitutionAndConnectionService connSvc = mock(InstitutionAndConnectionService.class);
        ArchiveRecordService archiveSvc = mock(ArchiveRecordService.class);
        ArchiveRecordRepository archiveRepo = mock(ArchiveRecordRepository.class);
        TaxonomyRepository taxRepo = mock(TaxonomyRepository.class);

        UUID userId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        UUID connId = UUID.randomUUID();
        UUID extRecId = UUID.randomUUID();
        UUID archiveId = UUID.randomUUID();

        IntegrationConnection conn = new IntegrationConnection(
            connId, UUID.randomUUID(), orgId, "Repo", RepositoryProtocol.OAI_PMH,
            "https://repo.example/oai", AuthenticationType.NONE, null, false, "oai_dc", "en",
            true, false, SyncFrequency.DAILY, ConnectionHealthStatus.HEALTHY, null, null, userId, Instant.now(), Instant.now()
        );
        when(connSvc.requireAuthorizedConnection(userId, false, connId, "integration.harvest.execute")).thenReturn(conn);

        ImportedRecordMapping mapping = new ImportedRecordMapping(
            UUID.randomUUID(), connId, extRecId, archiveId, orgId, "ACTIVE", 1,
            List.of("description"), Instant.now(), Instant.now()
        );
        when(repo.findImportedMappingsByConnection(connId)).thenReturn(List.of(mapping));
        when(repo.findExternalRecordById(extRecId)).thenReturn(Optional.of(new ExternalMetadataRecord(
            extRecId, connId, orgId, "oai:ex:1", "oai_dc", "<r/>",
            Map.of("title", "Externally Changed Title", "description", "Updated note"),
            Map.of(), List.of(), "hash", ExternalRecordStatus.IMPORTED, null, "CC-BY", "Univ", null, null, Instant.now()
        )));
        when(archiveRepo.findById(archiveId)).thenReturn(Optional.of(ArchiveRecord.builder()
            .id(archiveId).organizationId(orgId).collectionId(orgId).title("Locally Curated Title")
            .slug("s").description("Old note").categoryId(UUID.randomUUID()).primaryLanguageId(UUID.randomUUID())
            .visibility(ArchiveRecord.Visibility.ORGANIZATION).status(ArchiveRecord.Status.DRAFT).build()));
        when(repo.saveSynchronizationJob(any())).thenAnswer(inv -> inv.getArgument(0));

        HarvestImportAndSyncService service = new HarvestImportAndSyncService(
            repo, auth, connSvc, mappingEngine, new InteroperabilityProperties(), archiveSvc, archiveRepo, taxRepo
        );
        SynchronizationJob sync = service.synchronizeConnection(userId, false, connId, SyncMode.INCREMENTAL);

        // Protected 'title' creates CONFLICT_PENDING_REVIEW and does NOT overwrite title; unmanaged 'description' updates cleanly
        assertEquals(SyncJobStatus.CONFLICTS_PENDING, sync.status());
        assertEquals(1, sync.conflictsDetected());
        assertEquals(1, sync.appliedCount());
        verify(repo, never()).updateImportedArchiveFields(eq(archiveId), eq("Externally Changed Title"), any(), any());
    }

    @Test
    void serializesFormatsSafelyAndBlocksExpiredAndCrossOrgDownloads() {
        MetadataExportService serializer = new MetadataExportService(new ObjectMapper());
        String csv = serializer.serialize(ExportFormat.CSV, "Museum Trust", List.of(Map.of(
            "id", UUID.randomUUID(),
            "title", "=SUM(A1:A2)",
            "languageCode", "hi",
            "categoryName", "MANUSCRIPT",
            "region", "Raipur",
            "visibility", "PUBLIC",
            "aiIndexingAllowed", true
        )));
        assertTrue(csv.contains("\"'=SUM(A1:A2)\""));

        String xml = serializer.serialize(ExportFormat.DUBLIN_CORE_XML, "Museum Trust", List.of(Map.of(
            "id", UUID.randomUUID(), "title", "Folk <Song> & Scroll", "languageCode", "hne"
        )));
        assertTrue(xml.contains("<dc:title>Folk &lt;Song&gt; &amp; Scroll</dc:title>"));

        InteroperabilityRepository repo = mock(InteroperabilityRepository.class);
        InteroperabilityAuthorizationPort auth = mock(InteroperabilityAuthorizationPort.class);
        InteroperabilityExportAndRefService service = new InteroperabilityExportAndRefService(
            repo, auth, mock(InstitutionAndConnectionService.class),
            mock(IiifRepositoryAdapter.class), serializer, new InteroperabilityProperties()
        );

        UUID userId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        UUID expiredId = UUID.randomUUID();
        when(repo.findExportJobById(expiredId)).thenReturn(Optional.of(new ExportJob(
            expiredId, orgId, userId, null, ExportFormat.JSON, Map.of(), ExportStatus.COMPLETED,
            1, "{}", "exports/x.json", Instant.now().minus(1, ChronoUnit.HOURS), Instant.now().minus(2, ChronoUnit.DAYS), null
        )));
        assertThrows(AccessDeniedException.class, () -> service.downloadExport(userId, false, expiredId));

        doThrow(new AccessDeniedException("Cross-org denied"))
            .when(auth).assertOrganizationPermission(userId, orgId, "integration.export.create", false);
        assertThrows(AccessDeniedException.class, () -> service.createExport(userId, false, orgId, null, ExportFormat.JSON_LD, true));
    }
}
