package com.echoarchive.search;

import com.echoarchive.search.domain.model.IndexVersion;
import com.echoarchive.search.domain.model.IndexVersionStatus;
import com.echoarchive.search.domain.port.EmbeddingProvider;
import com.echoarchive.search.infrastructure.embedding.EmbeddingProperties;
import com.echoarchive.search.infrastructure.embedding.EmbeddingProviderRegistry;
import com.echoarchive.search.infrastructure.embedding.LocalFeatureHashEmbeddingProvider;
import com.echoarchive.search.infrastructure.embedding.LocalHttpEmbeddingProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class EmbeddingProviderTest {

    private HttpServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void localHttpProviderRetriesTransientFailuresAndValidatesDimension() throws Exception {
        AtomicInteger calls = new AtomicInteger(0);
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/embed", exchange -> {
            int attempt = calls.incrementAndGet();
            if (attempt == 1) {
                byte[] err = "busy".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(503, err.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(err);
                }
                return;
            }
            String json = "{\"embeddings\":[[0.6, 0.8, 0.0, 0.0]]}";
            byte[] ok = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, ok.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(ok);
            }
        });
        server.start();

        EmbeddingProperties props = new EmbeddingProperties();
        props.setMaxRetries(3);
        props.setRetryBackoffMs(10);
        props.getLocalHttp().setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());
        props.getLocalHttp().setDimension(4);
        props.getLocalHttp().setSupportedLanguages(Set.of("en", "hi"));

        LocalHttpEmbeddingProvider provider = new LocalHttpEmbeddingProvider(props, new ObjectMapper());
        float[] vec = provider.embed("Chhattisgarh folk song", "en");

        assertEquals(2, calls.get());
        assertEquals(4, vec.length);
        assertEquals(0.6f, vec[0], 0.001f);
        assertEquals(0.8f, vec[1], 0.001f);
    }

    @Test
    void rejectsWrongEmbeddingDimensionAndUnsupportedLanguage() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/embed", exchange -> {
            String json = "{\"embeddings\":[[0.1, 0.2]]}"; // wrong dimension (2 != 4)
            byte[] ok = json.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, ok.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(ok);
            }
        });
        server.start();

        EmbeddingProperties props = new EmbeddingProperties();
        props.getLocalHttp().setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());
        props.getLocalHttp().setDimension(4);
        props.getLocalHttp().setSupportedLanguages(Set.of("en", "hi"));

        LocalHttpEmbeddingProvider provider = new LocalHttpEmbeddingProvider(props, new ObjectMapper());

        assertThrows(IllegalArgumentException.class, () -> provider.embed("hello", "xx-unsupported"));
        assertThrows(IllegalArgumentException.class, () -> provider.embed("hello", "en"));
    }

    @Test
    void registryBlocksMixingIncompatibleModelsOrDimensions() {
        EmbeddingProperties props = new EmbeddingProperties();
        props.setActiveProvider("feature-hash-local");
        EmbeddingProvider featureHash = new LocalFeatureHashEmbeddingProvider(props);
        EmbeddingProviderRegistry registry = new EmbeddingProviderRegistry(List.of(featureHash), props);

        IndexVersion incompatible = new IndexVersion(
            UUID.randomUUID(), 1, "idx", "v1", "v1",
            "feature-hash-local", "unicode-ngram-hash", "1.0.0", 768, // wrong dimension 768 vs 384
            IndexVersionStatus.ACTIVE, 0, 0, Map.of(), null, Instant.now(), null, null, null
        );

        assertThrows(IllegalStateException.class, () -> registry.requireCompatibleForIndex(incompatible));
    }

    @Test
    void featureHashProviderProducesNormalizedMultilingualVectors() {
        EmbeddingProperties props = new EmbeddingProperties();
        LocalFeatureHashEmbeddingProvider provider = new LocalFeatureHashEmbeddingProvider(props);

        float[] v1 = provider.embed("छत्तीसगढ़ी पंडवानी लोकगाथा", "hne");
        float[] v2 = provider.embed("पंडवानी लोकगाथा छत्तीसगढ़ी", "hne");
        float[] v3 = provider.embed("quantum particle accelerator physics", "en");

        assertEquals(384, v1.length);
        assertTrue(cosine(v1, v2) > cosine(v1, v3));
    }

    private double cosine(float[] a, float[] b) {
        double dot = 0;
        for (int i = 0; i < a.length; i++) dot += a[i] * b[i];
        return dot;
    }
}
