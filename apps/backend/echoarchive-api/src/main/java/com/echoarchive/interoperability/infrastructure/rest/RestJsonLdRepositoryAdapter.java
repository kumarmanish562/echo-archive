package com.echoarchive.interoperability.infrastructure.rest;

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

@Component
public class RestJsonLdRepositoryAdapter implements RepositoryAdapter {

    private final SsrfProtectedHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public RestJsonLdRepositoryAdapter(SsrfProtectedHttpClient httpClient, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public RepositoryProtocol protocol() {
        return RepositoryProtocol.JSON_LD;
    }

    public boolean supports(RepositoryProtocol protocol) {
        return protocol == RepositoryProtocol.JSON_LD || protocol == RepositoryProtocol.REST_API;
    }

    @Override
    public ConnectionTestResult testConnection(IntegrationConnection connection, String resolvedCredential) {
        long start = System.currentTimeMillis();
        Map<String, String> headers = AdapterAuthHeaderSupport.buildAuthHeaders(connection, resolvedCredential);
        headers.putIfAbsent("Accept", "application/json, application/ld+json");
        var res = httpClient.fetch(connection.baseUrl(), connection.allowLocalMock(), headers);
        long latency = Math.max(1L, System.currentTimeMillis() - start);
        boolean ok = res.statusCode() >= 200 && res.statusCode() < 300;
        return new ConnectionTestResult(
            connection.id(),
            ok,
            ok ? ConnectionHealthStatus.HEALTHY : ConnectionHealthStatus.UNHEALTHY,
            connection.connectionName(),
            "JSON-LD/REST",
            latency,
            ok ? "Endpoint responded HTTP " + res.statusCode() : "HTTP " + res.statusCode()
        );
    }

    @Override
    public RepositoryCapabilities discoverCapabilities(IntegrationConnection connection, String resolvedCredential) {
        return new RepositoryCapabilities(
            connection.id(),
            connection.connectionName(),
            "1.0",
            List.of("json_ld", "generic_json"),
            List.of(),
            "unsupported",
            false
        );
    }

    @Override
    public HarvestPage harvest(HarvestRequest request) {
        Map<String, String> headers = AdapterAuthHeaderSupport.buildAuthHeaders(request.connection(), request.resolvedCredential());
        headers.putIfAbsent("Accept", "application/json, application/ld+json");
        var res = httpClient.fetch(request.connection().baseUrl(), request.connection().allowLocalMock(), headers);
        if (res.statusCode() < 200 || res.statusCode() >= 300) {
            throw new IllegalStateException("JSON-LD endpoint returned HTTP " + res.statusCode());
        }
        return parseJsonLdPayload(res.body());
    }

    public HarvestPage parseJsonLdPayload(byte[] payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            JsonNode itemsNode = root.has("items") ? root.get("items")
                : (root.has("records") ? root.get("records") : (root.isArray() ? root : null));
            List<HarvestedItem> items = new ArrayList<>();
            if (itemsNode != null && itemsNode.isArray()) {
                for (JsonNode n : itemsNode) {
                    parseSingleNode(n).ifPresent(items::add);
                }
            } else {
                parseSingleNode(root).ifPresent(items::add);
            }
            return new HarvestPage(items, null, Instant.now().toString());
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid JSON-LD payload: " + ex.getMessage(), ex);
        }
    }

    private Optional<HarvestedItem> parseSingleNode(JsonNode node) {
        if (node == null || !node.isObject()) return Optional.empty();
        String id = textOrNull(node, "identifier", "@id", "id");
        if (id == null) id = UUID.randomUUID().toString();

        Map<String, Object> parsed = new LinkedHashMap<>();
        putIfPresent(parsed, "title", textOrNull(node, "title", "name", "dc:title"));
        putIfPresent(parsed, "description", textOrNull(node, "description", "dc:description"));
        putIfPresent(parsed, "creator", textOrNull(node, "creator", "author", "dc:creator"));
        putIfPresent(parsed, "language", textOrNull(node, "inLanguage", "language", "dc:language"));
        putIfPresent(parsed, "date", textOrNull(node, "dateCreated", "date", "dc:date"));
        putIfPresent(parsed, "rights", textOrNull(node, "license", "rights", "dc:rights"));
        putIfPresent(parsed, "identifier", id);

        Map<String, Object> unknown = new LinkedHashMap<>();
        Set<String> knownKeys = Set.of(
            "@context", "@id", "@type", "id", "identifier", "title", "name", "dc:title",
            "description", "dc:description", "creator", "author", "dc:creator",
            "inLanguage", "language", "dc:language", "dateCreated", "date", "dc:date",
            "license", "rights", "dc:rights"
        );
        node.fields().forEachRemaining(e -> {
            if (!knownKeys.contains(e.getKey())) {
                unknown.put(e.getKey(), e.getValue().asText(e.getValue().toString()));
            }
        });

        String attribution = textOrNull(node, "publisher", "attribution", "creator");
        String rights = textOrNull(node, "license", "rights", "dc:rights");
        return Optional.of(new HarvestedItem(
            id, "json_ld", node.toString(), false,
            textOrNull(node, "dateModified", "updatedAt"),
            id.startsWith("http") ? id : null,
            parsed, unknown, rights, attribution
        ));
    }

    private String textOrNull(JsonNode node, String... keys) {
        for (String k : keys) {
            if (node.has(k) && !node.get(k).isNull()) {
                String v = node.get(k).asText();
                if (!v.isBlank()) return v;
            }
        }
        return null;
    }

    private void putIfPresent(Map<String, Object> map, String key, String val) {
        if (val != null && !val.isBlank()) map.put(key, val);
    }
}
