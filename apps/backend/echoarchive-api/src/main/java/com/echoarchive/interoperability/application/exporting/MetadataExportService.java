package com.echoarchive.interoperability.application.exporting;

import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.ExportFormat;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Serializes authorized archive records into Dublin Core XML, JSON, JSON-LD, and formula-safe CSV
 * preserving stable identifiers, attribution, rights, and external provenance context.
 */
@Component
public class MetadataExportService {

    private final ObjectMapper objectMapper;

    public MetadataExportService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String serialize(
        ExportFormat format,
        String institutionName,
        List<Map<String, Object>> records
    ) {
        return switch (format) {
            case DUBLIN_CORE_XML -> toDublinCoreXml(institutionName, records);
            case CSV -> toFormulaSafeCsv(institutionName, records);
            case JSON -> toJsonEnvelope(institutionName, records, false);
            case JSON_LD -> toJsonEnvelope(institutionName, records, true);
        };
    }

    private String toDublinCoreXml(String institutionName, List<Map<String, Object>> records) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<echoarchive:exports xmlns:oai_dc=\"http://www.openarchives.org/OAI/2.0/oai_dc/\" ")
          .append("xmlns:dc=\"http://purl.org/dc/elements/1.1/\" ")
          .append("xmlns:echoarchive=\"https://echoarchive.org/schemas/export/v1\">\n");
        for (Map<String, Object> r : records) {
            sb.append("  <oai_dc:dc>\n");
            appendXmlTag(sb, "dc:identifier", String.valueOf(r.get("id")));
            appendXmlTag(sb, "dc:title", stringVal(r.get("title")));
            appendXmlTag(sb, "dc:description", stringVal(r.get("description")));
            appendXmlTag(sb, "dc:creator", stringVal(r.get("creator")));
            appendXmlTag(sb, "dc:language", stringVal(r.get("languageCode")));
            appendXmlTag(sb, "dc:type", stringVal(r.get("categoryName")));
            appendXmlTag(sb, "dc:publisher", institutionName);
            appendXmlTag(sb, "dc:rights", stringVal(r.getOrDefault("rightsSummary", "Attribution preserved; verify local rights")));
            sb.append("  </oai_dc:dc>\n");
        }
        sb.append("</echoarchive:exports>\n");
        return sb.toString();
    }

    private String toFormulaSafeCsv(String institutionName, List<Map<String, Object>> records) {
        StringBuilder sb = new StringBuilder();
        sb.append("identifier,title,language,category,region,visibility,rights,institution\n");
        for (Map<String, Object> r : records) {
            sb.append(csvCell(r.get("id"))).append(',')
              .append(csvCell(r.get("title"))).append(',')
              .append(csvCell(r.get("languageCode"))).append(',')
              .append(csvCell(r.get("categoryName"))).append(',')
              .append(csvCell(r.get("region"))).append(',')
              .append(csvCell(r.get("visibility"))).append(',')
              .append(csvCell(r.getOrDefault("rightsSummary", "Attribution preserved"))).append(',')
              .append(csvCell(institutionName)).append('\n');
        }
        return sb.toString();
    }

    private String toJsonEnvelope(String institutionName, List<Map<String, Object>> records, boolean jsonLd) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (Map<String, Object> r : records) {
            Map<String, Object> item = new LinkedHashMap<>();
            if (jsonLd) {
                item.put("@type", "CreativeWork");
                item.put("@id", "urn:echoarchive:record:" + r.get("id"));
            }
            item.put("identifier", String.valueOf(r.get("id")));
            item.put("title", r.get("title"));
            item.put("language", r.get("languageCode"));
            item.put("category", r.get("categoryName"));
            item.put("description", r.get("description"));
            item.put("rights", Map.of(
                "reproduction", Boolean.FALSE.equals(r.get("aiIndexingAllowed")) ? "RESTRICTED" : "CONDITIONAL",
                "aiIndexing", Boolean.TRUE.equals(r.get("aiIndexingAllowed")) ? "ALLOWED" : "RESTRICTED",
                "visibility", String.valueOf(r.get("visibility"))
            ));
            item.put("provenance", Map.of(
                "institution", institutionName != null ? institutionName : "EchoArchive Organization",
                "sourceIdentifier", String.valueOf(r.get("id"))
            ));
            items.add(item);
        }

        Map<String, Object> envelope = new LinkedHashMap<>();
        if (jsonLd) {
            envelope.put("@context", Map.of(
                "@vocab", "https://schema.org/",
                "dc", "http://purl.org/dc/elements/1.1/"
            ));
        }
        envelope.put("schema", jsonLd ? "echoarchive.jsonld.v1" : "echoarchive.metadata.v1");
        envelope.put("recordCount", items.size());
        envelope.put("records", items);
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(envelope);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize metadata export", ex);
        }
    }

    private void appendXmlTag(StringBuilder sb, String tag, String val) {
        if (val == null || val.isBlank()) return;
        sb.append("    <").append(tag).append(">")
          .append(escapeXml(val))
          .append("</").append(tag).append(">\n");
    }

    private String escapeXml(String s) {
        return s.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;");
    }

    private String csvCell(Object raw) {
        if (raw == null) return "\"\"";
        String val = String.valueOf(raw);
        if (!val.isEmpty()) {
            char first = val.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@') {
                val = "'" + val;
            }
        }
        return "\"" + val.replace("\"", "\"\"") + "\"";
    }

    private String stringVal(Object raw) {
        return raw != null ? String.valueOf(raw) : null;
    }
}
