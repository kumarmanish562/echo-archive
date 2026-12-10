package com.echoarchive.interoperability;

import com.echoarchive.interoperability.config.InteroperabilityProperties;
import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.*;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;
import com.echoarchive.interoperability.infrastructure.iiif.IiifRepositoryAdapter;
import com.echoarchive.interoperability.infrastructure.oai.OaiPmhRepositoryAdapter;
import com.echoarchive.interoperability.infrastructure.rest.RestJsonLdRepositoryAdapter;
import com.echoarchive.interoperability.infrastructure.security.SecureXmlParser;
import com.echoarchive.interoperability.infrastructure.security.SsrfProtectedHttpClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class OaiPmhAndIiifAdapterTest {

    @Test
    void harvestsPaginatedOaiPmhWithResumptionTokenDeletedRecordsAndValidatesIiifAndJsonLd() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

        server.createContext("/oai", ex -> {
            String q = ex.getRequestURI().getQuery() != null ? ex.getRequestURI().getQuery() : "";
            String xml;
            if (q.contains("verb=Identify")) {
                xml = """
                    <OAI-PMH xmlns="http://www.openarchives.org/OAI/2.0/">
                      <Identify>
                        <repositoryName>Mock University Digital Heritage Repo</repositoryName>
                        <protocolVersion>2.0</protocolVersion>
                        <deletedRecord>persistent</deletedRecord>
                        <granularity>YYYY-MM-DD</granularity>
                      </Identify>
                    </OAI-PMH>
                    """;
            } else if (q.contains("verb=ListMetadataFormats")) {
                xml = """
                    <OAI-PMH xmlns="http://www.openarchives.org/OAI/2.0/">
                      <ListMetadataFormats><metadataFormat><metadataPrefix>oai_dc</metadataPrefix></metadataFormat></ListMetadataFormats>
                    </OAI-PMH>
                    """;
            } else if (q.contains("verb=ListSets")) {
                xml = """
                    <OAI-PMH xmlns="http://www.openarchives.org/OAI/2.0/">
                      <ListSets><set><setSpec>manuscripts</setSpec></set></ListSets>
                    </OAI-PMH>
                    """;
            } else if (q.contains("resumptionToken=page-2")) {
                xml = """
                    <OAI-PMH xmlns="http://www.openarchives.org/OAI/2.0/">
                      <ListRecords>
                        <record>
                          <header status="deleted"><identifier>oai:univ:deleted-1</identifier><datestamp>2026-10-02</datestamp></header>
                        </record>
                        <record xmlns:dc="http://purl.org/dc/elements/1.1/">
                          <header><identifier>oai:univ:ms-002</identifier><datestamp>2026-10-03</datestamp></header>
                          <metadata>
                            <oai_dc:dc xmlns:oai_dc="http://www.openarchives.org/OAI/2.0/oai_dc/">
                              <dc:title>Bastar Harvest Ballad</dc:title>
                              <dc:language>Chhattisgarhi</dc:language>
                              <dc:rights>CC-BY-4.0</dc:rights>
                            </oai_dc:dc>
                          </metadata>
                        </record>
                        <resumptionToken/>
                      </ListRecords>
                    </OAI-PMH>
                    """;
            } else {
                xml = """
                    <OAI-PMH xmlns="http://www.openarchives.org/OAI/2.0/">
                      <ListRecords>
                        <record xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:custom="https://repo.example/ns">
                          <header><identifier>oai:univ:ms-001</identifier><datestamp>2026-10-01</datestamp></header>
                          <metadata>
                            <oai_dc:dc xmlns:oai_dc="http://www.openarchives.org/OAI/2.0/oai_dc/">
                              <dc:title>Raipur Palm-Leaf Manuscript</dc:title>
                              <dc:description>Historical harvest song collection</dc:description>
                              <dc:language>hi</dc:language>
                              <dc:date>circa 1850</dc:date>
                              <dc:rights>Public Domain</dc:rights>
                              <custom:folioCount>24</custom:folioCount>
                            </oai_dc:dc>
                          </metadata>
                        </record>
                        <resumptionToken>page-2</resumptionToken>
                      </ListRecords>
                    </OAI-PMH>
                    """;
            }
            byte[] bytes = xml.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/xml");
            ex.sendResponseHeaders(200, bytes.length);
            ex.getResponseBody().write(bytes);
            ex.close();
        });

        server.createContext("/iiif/manifest.json", ex -> {
            String json = """
                {
                  "@context": "http://iiif.io/api/presentation/3/context.json",
                  "id": "https://museum.example/iiif/ms-001/manifest",
                  "type": "Manifest",
                  "label": { "en": [ "Ceremonial Painted Scroll" ] },
                  "requiredStatement": { "label": { "en": ["Attribution"] }, "value": { "en": ["Regional Museum"] } },
                  "rights": "http://creativecommons.org/licenses/by/4.0/",
                  "items": [
                    {
                      "id": "https://museum.example/iiif/canvas/1",
                      "width": 1200,
                      "height": 800,
                      "label": { "en": ["Folio 1r"] },
                      "items": [{ "items": [{ "body": { "id": "https://museum.example/images/1.jpg", "service": [{ "id": "https://museum.example/iiif/1" }] } }] }]
                    }
                  ]
                }
                """;
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(200, bytes.length);
            ex.getResponseBody().write(bytes);
            ex.close();
        });

        server.createContext("/jsonld", ex -> {
            String json = """
                {
                  "items": [
                    {
                      "@id": "https://library.example/records/99",
                      "title": "Folk Drum Oral History",
                      "inLanguage": "hne",
                      "license": "CC-BY-4.0",
                      "archivalShelfCode": "SHELF-B4"
                    }
                  ]
                }
                """;
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(200, bytes.length);
            ex.getResponseBody().write(bytes);
            ex.close();
        });

        server.start();
        try {
            int port = server.getAddress().getPort();
            InteroperabilityProperties props = new InteroperabilityProperties();
            props.setAllowLocalMockRepositories(true);
            SsrfProtectedHttpClient client = new SsrfProtectedHttpClient(props);

            OaiPmhRepositoryAdapter oaiAdapter = new OaiPmhRepositoryAdapter(client, new SecureXmlParser());
            IntegrationConnection oaiConn = new IntegrationConnection(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Mock Univ",
                RepositoryProtocol.OAI_PMH, "http://127.0.0.1:" + port + "/oai",
                AuthenticationType.NONE, null, false, "oai_dc", "en", true, true,
                SyncFrequency.DAILY, ConnectionHealthStatus.UNKNOWN, null, null, UUID.randomUUID(), Instant.now(), Instant.now()
            );

            ConnectionTestResult test = oaiAdapter.testConnection(oaiConn, null);
            assertTrue(test.reachable());
            assertEquals("Mock University Digital Heritage Repo", test.repositoryName());

            RepositoryCapabilities caps = oaiAdapter.discoverCapabilities(oaiConn, null);
            assertTrue(caps.metadataFormats().contains("oai_dc"));
            assertTrue(caps.availableSets().contains("manuscripts"));

            HarvestPage page1 = oaiAdapter.harvest(new HarvestRequest(oaiConn, null, null, "oai_dc", null, null, null, 50));
            assertEquals(1, page1.items().size());
            assertEquals("page-2", page1.nextResumptionToken());
            assertEquals("24", page1.items().get(0).unknownFields().get("folioCount"));

            HarvestPage page2 = oaiAdapter.harvest(new HarvestRequest(oaiConn, null, null, "oai_dc", null, null, "page-2", 50));
            assertEquals(2, page2.items().size());
            assertTrue(page2.items().get(0).deletedAtSource());
            assertNull(page2.nextResumptionToken());

            IiifRepositoryAdapter iiifAdapter = new IiifRepositoryAdapter(client, new ObjectMapper());
            IiifManifestRecord manifest = iiifAdapter.fetchAndParseManifest(
                "http://127.0.0.1:" + port + "/iiif/manifest.json", true, null, UUID.randomUUID(), UUID.randomUUID(), null, null
            );
            assertEquals("IIIF Presentation 3.0", manifest.iiifVersion());
            assertEquals("Regional Museum", manifest.attribution());
            assertEquals(1, manifest.canvasCount());
            assertEquals("Folio 1r", manifest.canvases().get(0).label());

            RestJsonLdRepositoryAdapter jsonLdAdapter = new RestJsonLdRepositoryAdapter(client, new ObjectMapper());
            IntegrationConnection jConn = new IntegrationConnection(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Mock JSON-LD",
                RepositoryProtocol.JSON_LD, "http://127.0.0.1:" + port + "/jsonld",
                AuthenticationType.NONE, null, false, "json_ld", "en", true, true,
                SyncFrequency.MANUAL, ConnectionHealthStatus.UNKNOWN, null, null, UUID.randomUUID(), Instant.now(), Instant.now()
            );
            HarvestPage jPage = jsonLdAdapter.harvest(new HarvestRequest(jConn, null, null, "json_ld", null, null, null, 50));
            assertEquals(1, jPage.items().size());
            assertEquals("SHELF-B4", jPage.items().get(0).unknownFields().get("archivalShelfCode"));
        } finally {
            server.stop(0);
        }
    }
}
