package com.echoarchive.interoperability.infrastructure.oai;

import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.*;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;
import com.echoarchive.interoperability.domain.port.RepositoryAdapter;
import com.echoarchive.interoperability.infrastructure.security.AdapterAuthHeaderSupport;
import com.echoarchive.interoperability.infrastructure.security.SecureXmlParser;
import com.echoarchive.interoperability.infrastructure.security.SsrfProtectedHttpClient;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringWriter;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * OAI-PMH 2.0 protocol adapter supporting Identify, ListMetadataFormats, ListSets,
 * ListRecords/ListIdentifiers, GetRecord, resumption tokens, and deleted record semantics.
 */
@Component
public class OaiPmhRepositoryAdapter implements RepositoryAdapter {

    private final SsrfProtectedHttpClient httpClient;
    private final SecureXmlParser xmlParser;

    public OaiPmhRepositoryAdapter(SsrfProtectedHttpClient httpClient, SecureXmlParser xmlParser) {
        this.httpClient = httpClient;
        this.xmlParser = xmlParser;
    }

    @Override
    public RepositoryProtocol protocol() {
        return RepositoryProtocol.OAI_PMH;
    }

    @Override
    public ConnectionTestResult testConnection(IntegrationConnection connection, String resolvedCredential) {
        long start = System.currentTimeMillis();
        Map<String, String> headers = AdapterAuthHeaderSupport.buildAuthHeaders(connection, resolvedCredential);
        String url = appendQuery(connection.baseUrl(), "verb=Identify");
        var res = httpClient.fetch(url, connection.allowLocalMock(), headers);
        long latency = Math.max(1L, System.currentTimeMillis() - start);
        if (res.statusCode() < 200 || res.statusCode() >= 300) {
            return new ConnectionTestResult(
                connection.id(), false, ConnectionHealthStatus.UNHEALTHY, null, "2.0", latency,
                "HTTP " + res.statusCode() + " from OAI-PMH Identify endpoint"
            );
        }
        Document doc = xmlParser.parse(res.body());
        String repoName = firstTagText(doc, "repositoryName");
        String protocolVersion = firstTagText(doc, "protocolVersion");
        return new ConnectionTestResult(
            connection.id(),
            true,
            ConnectionHealthStatus.HEALTHY,
            repoName != null ? repoName : connection.connectionName(),
            protocolVersion != null ? protocolVersion : "2.0",
            latency,
            "OAI-PMH Identify succeeded"
        );
    }

    @Override
    public RepositoryCapabilities discoverCapabilities(IntegrationConnection connection, String resolvedCredential) {
        Map<String, String> headers = AdapterAuthHeaderSupport.buildAuthHeaders(connection, resolvedCredential);
        Document identifyDoc = xmlParser.parse(
            httpClient.fetch(appendQuery(connection.baseUrl(), "verb=Identify"), connection.allowLocalMock(), headers).body()
        );
        String repoName = Optional.ofNullable(firstTagText(identifyDoc, "repositoryName")).orElse(connection.connectionName());
        String version = Optional.ofNullable(firstTagText(identifyDoc, "protocolVersion")).orElse("2.0");
        String deletedPolicy = Optional.ofNullable(firstTagText(identifyDoc, "deletedRecord")).orElse("transient");
        String granularity = Optional.ofNullable(firstTagText(identifyDoc, "granularity")).orElse("YYYY-MM-DD");

        List<String> formats = new ArrayList<>();
        try {
            Document fmtDoc = xmlParser.parse(
                httpClient.fetch(appendQuery(connection.baseUrl(), "verb=ListMetadataFormats"), connection.allowLocalMock(), headers).body()
            );
            NodeList list = fmtDoc.getElementsByTagNameNS("*", "metadataPrefix");
            for (int i = 0; i < list.getLength(); i++) {
                String txt = list.item(i).getTextContent().trim();
                if (!txt.isBlank()) formats.add(txt);
            }
        } catch (RuntimeException ignored) {
            formats.add("oai_dc");
        }
        if (formats.isEmpty()) formats.add("oai_dc");

        List<String> sets = new ArrayList<>();
        try {
            Document setsDoc = xmlParser.parse(
                httpClient.fetch(appendQuery(connection.baseUrl(), "verb=ListSets"), connection.allowLocalMock(), headers).body()
            );
            NodeList list = setsDoc.getElementsByTagNameNS("*", "setSpec");
            for (int i = 0; i < list.getLength(); i++) {
                String txt = list.item(i).getTextContent().trim();
                if (!txt.isBlank()) sets.add(txt);
            }
        } catch (RuntimeException ignored) {
            // Repositories may optionally omit sets (noSetHierarchy)
        }

        return new RepositoryCapabilities(
            connection.id(),
            repoName,
            version,
            formats,
            sets,
            deletedPolicy,
            granularity != null && !granularity.isBlank()
        );
    }

    @Override
    public HarvestPage harvest(HarvestRequest request) {
        Map<String, String> headers = AdapterAuthHeaderSupport.buildAuthHeaders(request.connection(), request.resolvedCredential());
        StringBuilder qs = new StringBuilder("verb=ListRecords");
        String prefix = request.metadataPrefix() != null && !request.metadataPrefix().isBlank()
            ? request.metadataPrefix()
            : request.connection().metadataFormat();

        if (request.resumptionToken() != null && !request.resumptionToken().isBlank()) {
            qs.append("&resumptionToken=").append(urlEncode(request.resumptionToken()));
        } else {
            qs.append("&metadataPrefix=").append(urlEncode(prefix != null ? prefix : "oai_dc"));
            if (request.setSpec() != null && !request.setSpec().isBlank()) {
                qs.append("&set=").append(urlEncode(request.setSpec()));
            }
            if (request.fromDate() != null && !request.fromDate().isBlank()) {
                qs.append("&from=").append(urlEncode(request.fromDate()));
            }
            if (request.untilDate() != null && !request.untilDate().isBlank()) {
                qs.append("&until=").append(urlEncode(request.untilDate()));
            }
        }

        String url = appendQuery(request.connection().baseUrl(), qs.toString());
        var res = httpClient.fetch(url, request.connection().allowLocalMock(), headers);
        if (res.statusCode() < 200 || res.statusCode() >= 300) {
            throw new IllegalStateException("OAI-PMH ListRecords failed with HTTP " + res.statusCode());
        }
        return parseListRecordsDocument(res.body(), prefix);
    }

    public HarvestPage parseListRecordsDocument(byte[] xmlBytes, String defaultFormat) {
        Document doc = xmlParser.parse(xmlBytes);

        NodeList errorNodes = doc.getElementsByTagNameNS("*", "error");
        if (errorNodes.getLength() > 0) {
            Element err = (Element) errorNodes.item(0);
            String code = err.getAttribute("code");
            if ("noRecordsMatch".equalsIgnoreCase(code)) {
                return new HarvestPage(List.of(), null, null);
            }
            throw new IllegalStateException("OAI-PMH error (" + code + "): " + err.getTextContent().trim());
        }

        NodeList records = doc.getElementsByTagNameNS("*", "record");
        List<HarvestedItem> items = new ArrayList<>();
        String latestDatestamp = null;

        for (int i = 0; i < records.getLength(); i++) {
            Element recordEl = (Element) records.item(i);
            Element headerEl = firstChildElement(recordEl, "header");
            if (headerEl == null) continue;

            boolean deleted = "deleted".equalsIgnoreCase(headerEl.getAttribute("status"));
            String identifier = childText(headerEl, "identifier");
            String datestamp = childText(headerEl, "datestamp");
            if (datestamp != null && (latestDatestamp == null || datestamp.compareTo(latestDatestamp) > 0)) {
                latestDatestamp = datestamp;
            }
            if (identifier == null || identifier.isBlank()) continue;

            Map<String, Object> parsedFields = new LinkedHashMap<>();
            Map<String, Object> unknownFields = new LinkedHashMap<>();

            Element metadataEl = firstChildElement(recordEl, "metadata");
            if (metadataEl != null) {
                extractDublinCoreAndUnknown(metadataEl, parsedFields, unknownFields);
            }

            String rights = stringVal(parsedFields.get("rights"));
            String attribution = stringVal(parsedFields.getOrDefault("publisher", parsedFields.get("creator")));
            String rawRecordXml = serializeElement(recordEl);

            items.add(new HarvestedItem(
                identifier,
                defaultFormat != null ? defaultFormat : "oai_dc",
                rawRecordXml,
                deleted,
                datestamp,
                identifier.startsWith("http") ? identifier : null,
                parsedFields,
                unknownFields,
                rights,
                attribution
            ));
        }

        String nextToken = firstTagText(doc, "resumptionToken");
        if (nextToken != null && nextToken.isBlank()) {
            nextToken = null;
        }
        return new HarvestPage(items, nextToken, latestDatestamp);
    }

    private void extractDublinCoreAndUnknown(
        Element metadataRoot,
        Map<String, Object> parsedFields,
        Map<String, Object> unknownFields
    ) {
        Set<String> dcKnown = Set.of(
            "title", "description", "creator", "language", "subject",
            "date", "type", "identifier", "rights", "publisher", "source", "coverage"
        );
        NodeList descendants = metadataRoot.getElementsByTagNameNS("*", "*");
        for (int i = 0; i < descendants.getLength(); i++) {
            Element el = (Element) descendants.item(i);
            String local = el.getLocalName() != null ? el.getLocalName() : el.getNodeName();
            String val = el.getTextContent() != null ? el.getTextContent().trim() : "";
            if (val.isBlank() || "dc".equalsIgnoreCase(local)) continue;
            if (dcKnown.contains(local.toLowerCase(Locale.ROOT))) {
                String key = local.toLowerCase(Locale.ROOT);
                parsedFields.merge(key, val, (oldV, newV) -> oldV + "; " + newV);
            } else {
                unknownFields.merge(local, val, (oldV, newV) -> oldV + "; " + newV);
            }
        }
    }

    private String serializeElement(Element element) {
        try {
            var tf = TransformerFactory.newInstance();
            var t = tf.newTransformer();
            t.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
            StringWriter sw = new StringWriter();
            t.transform(new DOMSource(element), new StreamResult(sw));
            return sw.toString();
        } catch (Exception ex) {
            return "<record/>";
        }
    }

    private String appendQuery(String baseUrl, String query) {
        return baseUrl.contains("?") ? baseUrl + "&" + query : baseUrl + "?" + query;
    }

    private String urlEncode(String val) {
        return URLEncoder.encode(val, StandardCharsets.UTF_8);
    }

    private String firstTagText(Document doc, String localName) {
        NodeList nl = doc.getElementsByTagNameNS("*", localName);
        if (nl.getLength() == 0) {
            nl = doc.getElementsByTagName(localName);
        }
        if (nl.getLength() == 0) return null;
        String text = nl.item(0).getTextContent();
        return text != null ? text.trim() : null;
    }

    private Element firstChildElement(Element parent, String localName) {
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node n = children.item(i);
            if (n instanceof Element el) {
                String ln = el.getLocalName() != null ? el.getLocalName() : el.getNodeName();
                if (localName.equals(ln)) return el;
            }
        }
        return null;
    }

    private String childText(Element parent, String localName) {
        Element el = firstChildElement(parent, localName);
        return el != null && el.getTextContent() != null ? el.getTextContent().trim() : null;
    }

    private String stringVal(Object obj) {
        return obj != null ? String.valueOf(obj) : null;
    }
}
