package com.echoarchive.interoperability.infrastructure.security;

import com.echoarchive.interoperability.config.InteroperabilityProperties;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;

/**
 * Security boundary guarding all outbound HTTP requests to external institutional repositories.
 * Enforces URL/DNS/IP SSRF blocking, per-hop redirect validation, strict timeouts, and response-size caps.
 */
@Component
public class SsrfProtectedHttpClient {

    private final InteroperabilityProperties properties;
    private final HttpClient httpClient;

    public SsrfProtectedHttpClient(InteroperabilityProperties properties) {
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(Duration.ofMillis(Math.max(500, properties.getConnectionTimeoutMs())))
            .build();
    }

    public HttpFetchResult fetch(
        String targetUrl,
        boolean allowLocalMock,
        Map<String, String> headers
    ) {
        URI currentUri = validateAndResolveUrl(targetUrl, allowLocalMock);
        int maxRedirects = Math.max(0, properties.getMaxRedirects());

        for (int hop = 0; hop <= maxRedirects; hop++) {
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder(currentUri)
                .timeout(Duration.ofMillis(Math.max(1000, properties.getReadTimeoutMs())))
                .header("User-Agent", "EchoArchive-Interoperability/1.0")
                .GET();

            if (headers != null) {
                for (Map.Entry<String, String> entry : headers.entrySet()) {
                    if (entry.getKey() != null && entry.getValue() != null) {
                        reqBuilder.header(entry.getKey(), entry.getValue());
                    }
                }
            }

            try {
                HttpResponse<InputStream> response = httpClient.send(
                    reqBuilder.build(),
                    HttpResponse.BodyHandlers.ofInputStream()
                );
                int status = response.statusCode();
                if (status >= 300 && status < 400) {
                    closeQuietly(response.body());
                    if (hop == maxRedirects) {
                        throw new SsrfProtectionException("Exceeded maximum allowed HTTP redirects: " + maxRedirects);
                    }
                    String location = response.headers().firstValue("Location")
                        .orElseThrow(() -> new SsrfProtectionException("Redirect response missing Location header"));
                    URI resolvedRedirect = currentUri.resolve(location);
                    currentUri = validateAndResolveUrl(resolvedRedirect.toString(), allowLocalMock);
                    continue;
                }

                byte[] body = readBoundedBody(response.body(), properties.getMaxResponseBytes());
                String contentType = response.headers().firstValue("Content-Type").orElse("application/octet-stream");
                return new HttpFetchResult(status, contentType, body, currentUri.toString());
            } catch (SsrfProtectionException ex) {
                throw ex;
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("External request interrupted", ex);
            } catch (IOException ex) {
                throw new IllegalStateException("External repository request failed: " + ex.getMessage(), ex);
            }
        }
        throw new SsrfProtectionException("Unable to fetch external repository URL safely");
    }

    public URI validateAndResolveUrl(String rawUrl, boolean allowLocalMock) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new SsrfProtectionException("Repository URL cannot be blank");
        }
        URI uri;
        try {
            uri = URI.create(rawUrl.trim());
        } catch (IllegalArgumentException ex) {
            throw new SsrfProtectionException("Malformed repository URL");
        }

        String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.ROOT) : "";
        boolean localAllowed = allowLocalMock && properties.isAllowLocalMockRepositories();

        if (!"https".equals(scheme) && !("http".equals(scheme) && (localAllowed || !properties.isRequireHttpsDefault()))) {
            throw new SsrfProtectionException("Disallowed URI scheme '" + scheme + "'; HTTPS is required");
        }
        if (uri.getUserInfo() != null) {
            throw new SsrfProtectionException("Embedded credentials in URL userinfo are prohibited");
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new SsrfProtectionException("Repository URL must specify a valid host");
        }

        String lowerHost = host.toLowerCase(Locale.ROOT);
        if (!localAllowed && ("localhost".equals(lowerHost) || lowerHost.endsWith(".local") || lowerHost.endsWith(".internal"))) {
            throw new SsrfProtectionException("Loopback or internal hostname blocked by SSRF policy: " + host);
        }

        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            if (addresses.length == 0) {
                throw new SsrfProtectionException("Unable to resolve host: " + host);
            }
            for (InetAddress addr : addresses) {
                if (isBlockedAddress(addr, localAllowed)) {
                    throw new SsrfProtectionException(
                        "Target host resolved to blocked non-public address range (" + host + ")"
                    );
                }
            }
        } catch (SsrfProtectionException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new SsrfProtectionException("DNS resolution failed for host: " + host);
        }

        return uri;
    }

    private boolean isBlockedAddress(InetAddress addr, boolean localAllowed) {
        if (localAllowed && addr.isLoopbackAddress()) {
            return false;
        }
        if (addr.isAnyLocalAddress()
            || addr.isLoopbackAddress()
            || addr.isLinkLocalAddress()
            || addr.isSiteLocalAddress()
            || addr.isMulticastAddress()) {
            return true;
        }
        byte[] raw = addr.getAddress();
        if (raw.length == 4) {
            int first = raw[0] & 0xFF;
            int second = raw[1] & 0xFF;
            // CGNAT 100.64.0.0/10 and benchmark/metadata blocks
            if (first == 100 && second >= 64 && second <= 127) {
                return true;
            }
            if (first == 0 || first == 169 && second == 254) {
                return true;
            }
        }
        if (addr instanceof Inet6Address && raw.length == 16) {
            int firstByte = raw[0] & 0xFF;
            // IPv6 Unique Local Address fc00::/7
            if ((firstByte & 0xFE) == 0xFC) {
                return true;
            }
        }
        return false;
    }

    private byte[] readBoundedBody(InputStream in, int maxBytes) throws IOException {
        try (InputStream stream = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int total = 0;
            int read;
            while ((read = stream.read(buffer)) != -1) {
                total += read;
                if (total > maxBytes) {
                    throw new SsrfProtectionException("External repository response exceeded limit of " + maxBytes + " bytes");
                }
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        }
    }

    private void closeQuietly(InputStream in) {
        if (in != null) {
            try {
                in.close();
            } catch (IOException ignored) {
            }
        }
    }

    public record HttpFetchResult(int statusCode, String contentType, byte[] body, String finalUrl) {}
}
