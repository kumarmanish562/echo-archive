package com.echoarchive.interoperability.infrastructure.iiif;

import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.ConnectionHealthStatus;
import com.echoarchive.interoperability.domain.model.InteroperabilityEnums.RepositoryProtocol;
import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;
import com.echoarchive.interoperability.domain.port.RepositoryAdapter;
import com.echoarchive.interoperability.infrastructure.security.AdapterAuthHeaderSupport;
import com.echoarchive.interoperability.infrastructure.security.SsrfProtectedHttpClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;

/**
 * Dedicated IIIF Presentation API (v2 / v3) & Image API adapter.
 * Parses external manifest metadata, rights/attribution, and canvases strictly without auto-downloading images.
 */
@Component
public class IiifRepositoryAdapter implements RepositoryAdapter {

    private final SsrfProtectedHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public IiifRepositoryAdapter(SsrfProtectedHttpClient httpClient, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public RepositoryProtocol protocol() {
        return RepositoryProtocol.IIIF;
    }

    @Override
    public ConnectionTestResult testConnection(IntegrationConnection connection, String resolvedCredential) {
        long start = System.currentTimeMillis();
        Map<String, String> headers = AdapterAuthHeaderSupport.buildAuthHeaders(connection, resolvedCredential);
        headers.putIfAbsent("Accept", "application/json, application/ld+json");
        var res = httpClient.fetch(connection.baseUrl(), connection.allowLocalMock(), headers);
        long latency = Math.max(1L, System.currentTimeMillis() - start);
        if (res.statusCode() < 200 || res.statusCode() >= 300) {
            return new ConnectionTestResult(
                connection.id(), false, ConnectionHealthStatus.UNHEALTHY, null, "IIIF", latency,
                "HTTP " + res.statusCode() + " fetching IIIF manifest"
            );
        }
        IiifManifestRecord parsed = parseManifest(res.body(), connection.baseUrl(), connection.id(), connection.organizationId(), connection.createdBy());
        return new ConnectionTestResult(
            connection.id(), true, ConnectionHealthStatus.HEALTHY,
            parsed.label(), parsed.iiifVersion(), latency,
            "IIIF manifest validated (" + parsed.canvasCount() + " canvases)"
        );
    }

    @Override
    public RepositoryCapabilities discoverCapabilities(IntegrationConnection connection, String resolvedCredential) {
        var res = httpClient.fetch(
            connection.baseUrl(),
            connection.allowLocalMock(),
            AdapterAuthHeaderSupport.buildAuthHeaders(connection, resolvedCredential)
        );
        IiifManifestRecord manifest = parseManifest(res.body(), connection.baseUrl(), connection.id(), connection.organizationId(), connection.createdBy());
        return new RepositoryCapabilities(
            connection.id(),
            manifest.label(),
            manifest.iiifVersion(),
            List.of("iiif_presentation", "json_ld"),
            List.of(),
            "not-applicable",
            false
        );
    }

    @Override
    public HarvestPage harvest(HarvestRequest request) {
        // IIIF manifest validation yields presentation reference metadata, never copies binary images
        var res = httpClient.fetch(
            request.connection().baseUrl(),
            request.connection().allowLocalMock(),
            AdapterAuthHeaderSupport.buildAuthHeaders(request.connection(), request.resolvedCredential())
        );
        IiifManifestRecord manifest = parseManifest(
            res.body(),
            request.connection().baseUrl(),
            request.connection().id(),
            request.connection().organizationId(),
            request.connection().createdBy()
        );
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("title", manifest.label());
        fields.put("description", manifest.description());
        fields.put("rights", manifest.licenseUrl());
        fields.put("attribution", manifest.attribution());
        fields.put("identifier", manifest.manifestUrl());
        fields.put("type", "IIIF_MANIFEST");
        fields.put("canvasCount", manifest.canvasCount());

        HarvestedItem item = new HarvestedItem(
            manifest.manifestUrl(),
            "iiif_presentation",
            new String(res.body()),
            false,
            Instant.now().toString(),
            manifest.manifestUrl(),
            fields,
            Map.of("iiifVersion", manifest.iiifVersion()),
            manifest.licenseUrl(),
            manifest.attribution()
        );
        return new HarvestPage(List.of(item), null, Instant.now().toString());
    }

    public IiifManifestRecord fetchAndParseManifest(
        String manifestUrl,
        boolean allowLocalMock,
        UUID connectionId,
        UUID organizationId,
        UUID userId,
        IntegrationConnection optionalConn,
        String resolvedSecret
    ) {
        Map<String, String> headers = optionalConn != null
            ? AdapterAuthHeaderSupport.buildAuthHeaders(optionalConn, resolvedSecret)
            : new HashMap<>();
        headers.putIfAbsent("Accept", "application/json, application/ld+json");
        var res = httpClient.fetch(manifestUrl, allowLocalMock, headers);
        if (res.statusCode() < 200 || res.statusCode() >= 300) {
            throw new IllegalStateException("IIIF manifest fetch returned HTTP " + res.statusCode());
        }
        return parseManifest(res.body(), res.finalUrl(), connectionId, organizationId, userId);
    }

    public IiifManifestRecord parseManifest(
        byte[] jsonBytes,
        String manifestUrl,
        UUID connectionId,
        UUID organizationId,
        UUID createdBy
    ) {
        try {
            JsonNode root = objectMapper.readTree(jsonBytes);
            String context = root.path("@context").asText("");
            String iiifVersion = context.contains("/presentation/3") ? "IIIF Presentation 3.0" : "IIIF Presentation 2.1";
            String label = extractLocalizedText(root.get("label"));
            if (label == null || label.isBlank()) {
                label = "Untitled IIIF Manifest";
            }
            String attribution = extractLocalizedText(root.get("attribution"));
            if (attribution == null) {
                attribution = extractLocalizedText(root.path("requiredStatement").get("value"));
            }
            String license = root.has("license") ? root.get("license").asText() : root.path("rights").asText(null);
            String description = extractLocalizedText(root.get("description"));
            if (description == null) {
                description = extractLocalizedText(root.get("summary"));
            }

            List<Map<String, Object>> metadataEntries = new ArrayList<>();
            if (root.has("metadata") && root.get("metadata").isArray()) {
                for (JsonNode m : root.get("metadata")) {
                    metadataEntries.add(Map.of(
                        "label", Optional.ofNullable(extractLocalizedText(m.get("label"))).orElse("Metadata"),
                        "value", Optional.ofNullable(extractLocalizedText(m.get("value"))).orElse("")
                    ));
                }
            }

            List<IiifCanvas> canvases = new ArrayList<>();
            // IIIF v3 items[] or IIIF v2 sequences[0].canvases[]
            JsonNode itemsNode = root.get("items");
            if (itemsNode != null && itemsNode.isArray()) {
                parseV3Canvases(itemsNode, canvases);
            } else if (root.has("sequences") && root.get("sequences").isArray() && root.get("sequences").size() > 0) {
                JsonNode v2Canvases = root.get("sequences").get(0).get("canvases");
                if (v2Canvases != null && v2Canvases.isArray()) {
                    parseV2Canvases(v2Canvases, canvases);
                }
            }

            return new IiifManifestRecord(
                UUID.randomUUID(),
                connectionId,
                organizationId,
                manifestUrl,
                iiifVersion,
                label,
                attribution,
                license,
                description,
                canvases.size(),
                metadataEntries,
                canvases,
                Instant.now(),
                createdBy
            );
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid IIIF Presentation manifest: " + ex.getMessage(), ex);
        }
    }

    private void parseV3Canvases(JsonNode items, List<IiifCanvas> out) {
        int idx = 1;
        for (JsonNode c : items) {
            String cid = c.path("id").asText("canvas-" + idx);
            String label = Optional.ofNullable(extractLocalizedText(c.get("label"))).orElse("Canvas " + idx);
            Integer width = c.has("width") ? c.get("width").asInt() : null;
            Integer height = c.has("height") ? c.get("height").asInt() : null;
            String imageUrl = c.path("items").path(0).path("items").path(0).path("body").path("id").asText(null);
            String serviceUrl = c.path("items").path(0).path("items").path(0).path("body").path("service").path(0).path("id").asText(null);
            out.add(new IiifCanvas(cid, label, serviceUrl, imageUrl, width, height));
            idx++;
        }
    }

    private void parseV2Canvases(JsonNode canvases, List<IiifCanvas> out) {
        int idx = 1;
        for (JsonNode c : canvases) {
            String cid = c.path("@id").asText("canvas-" + idx);
            String label = Optional.ofNullable(extractLocalizedText(c.get("label"))).orElse("Canvas " + idx);
            Integer width = c.has("width") ? c.get("width").asInt() : null;
            Integer height = c.has("height") ? c.get("height").asInt() : null;
            JsonNode res = c.path("images").path(0).path("resource");
            String imageUrl = res.path("@id").asText(null);
            String serviceUrl = res.path("service").path("@id").asText(null);
            out.add(new IiifCanvas(cid, label, serviceUrl, imageUrl, width, height));
            idx++;
        }
    }

    private String extractLocalizedText(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) return null;
        if (node.isTextual()) return node.asText();
        if (node.isArray() && node.size() > 0) return extractLocalizedText(node.get(0));
        if (node.isObject()) {
            var fields = node.fields();
            while (fields.hasNext()) {
                var entry = fields.next();
                if (!entry.getKey().startsWith("@") && entry.getValue().isArray() && entry.getValue().size() > 0) {
                    return entry.getValue().get(0).asText();
                }
                if ("@value".equals(entry.getKey())) {
                    return entry.getValue().asText();
                }
            }
        }
        return null;
    }
}
