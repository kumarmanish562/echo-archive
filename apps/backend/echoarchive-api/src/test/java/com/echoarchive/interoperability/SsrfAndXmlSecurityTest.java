package com.echoarchive.interoperability;

import com.echoarchive.interoperability.config.InteroperabilityProperties;
import com.echoarchive.interoperability.infrastructure.security.AesCredentialCipher;
import com.echoarchive.interoperability.infrastructure.security.SecureXmlParser;
import com.echoarchive.interoperability.infrastructure.security.SsrfProtectedHttpClient;
import com.echoarchive.interoperability.infrastructure.security.SsrfProtectionException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SsrfAndXmlSecurityTest {

    private SsrfProtectedHttpClient clientWithMockAllowed(boolean allowMock, int maxBytes) {
        InteroperabilityProperties props = new InteroperabilityProperties();
        props.setAllowLocalMockRepositories(allowMock);
        props.setMaxResponseBytes(maxBytes);
        props.setMaxRedirects(2);
        return new SsrfProtectedHttpClient(props);
    }

    @Test
    void blocksPrivateLoopbackLinkLocalAndMetadataAddresses() {
        SsrfProtectedHttpClient client = clientWithMockAllowed(false, 1024 * 1024);

        assertThrows(SsrfProtectionException.class, () -> client.validateAndResolveUrl("http://127.0.0.1:8080/oai", false));
        assertThrows(SsrfProtectionException.class, () -> client.validateAndResolveUrl("https://localhost/oai", true));
        assertThrows(SsrfProtectionException.class, () -> client.validateAndResolveUrl("https://10.0.0.15/oai", false));
        assertThrows(SsrfProtectionException.class, () -> client.validateAndResolveUrl("https://192.168.1.50/oai", false));
        assertThrows(SsrfProtectionException.class, () -> client.validateAndResolveUrl("https://169.254.169.254/latest/meta-data", false));
        assertThrows(SsrfProtectionException.class, () -> client.validateAndResolveUrl("http://repository.example.edu/oai", false));
    }

    @Test
    void blocksRedirectsToPrivateNetworksAndEnforcesResponseSizeLimit() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/redirect-metadata", ex -> {
            ex.getResponseHeaders().add("Location", "http://169.254.169.254/latest/meta-data/");
            ex.sendResponseHeaders(302, -1);
            ex.close();
        });
        server.createContext("/oversized", ex -> {
            byte[] payload = "A".repeat(2048).getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(200, payload.length);
            ex.getResponseBody().write(payload);
            ex.close();
        });
        server.start();
        try {
            int port = server.getAddress().getPort();
            SsrfProtectedHttpClient client = clientWithMockAllowed(true, 512);

            assertThrows(
                SsrfProtectionException.class,
                () -> client.fetch("http://127.0.0.1:" + port + "/redirect-metadata", true, Map.of())
            );
            assertThrows(
                SsrfProtectionException.class,
                () -> client.fetch("http://127.0.0.1:" + port + "/oversized", true, Map.of())
            );
        } finally {
            server.stop(0);
        }
    }

    @Test
    void secureXmlParserRejectsXxeAndDoctypeAndCipherEncryptsSafely() {
        SecureXmlParser parser = new SecureXmlParser();
        String xxePayload = """
            <?xml version="1.0"?>
            <!DOCTYPE foo [ <!ENTITY xxe SYSTEM "http://127.0.0.1:9999/secret"> ]>
            <root>&xxe;</root>
            """;
        assertThrows(IllegalArgumentException.class, () -> parser.parse(xxePayload.getBytes(StandardCharsets.UTF_8)));

        InteroperabilityProperties props = new InteroperabilityProperties();
        props.setCredentialMasterKey("unit-test-encryption-key-material");
        AesCredentialCipher cipher = new AesCredentialCipher(props);

        var enc1 = cipher.encrypt("super-secret-api-token");
        var enc2 = cipher.encrypt("super-secret-api-token");
        assertNotEquals("super-secret-api-token", enc1.encryptedBase64());
        assertNotEquals(enc1.ivBase64(), enc2.ivBase64());
        assertEquals("super-secret-api-token", cipher.decrypt(enc1.encryptedBase64(), enc1.ivBase64()));
    }
}
