package com.echoarchive.governance.security;

import com.echoarchive.governance.config.HardeningProperties;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Combined security boundary enforcing API rate limits, pagination/input bounds,
 * private response cache controls, correlation ID propagation, and Micrometer observability.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class RateLimitAndRequestValidationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitAndRequestValidationFilter.class);

    private record WindowCounter(long windowEpoch, AtomicInteger count) {}

    private final HardeningProperties properties;
    private final MeterRegistry meterRegistry;
    private final Map<String, WindowCounter> windows = new ConcurrentHashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public RateLimitAndRequestValidationFilter(
        ObjectProvider<HardeningProperties> propertiesProvider,
        ObjectProvider<MeterRegistry> meterRegistryProvider
    ) {
        this.properties = propertiesProvider != null
            ? propertiesProvider.getIfAvailable(HardeningProperties::new)
            : new HardeningProperties();
        this.meterRegistry = meterRegistryProvider != null ? meterRegistryProvider.getIfAvailable() : null;
    }

    public RateLimitAndRequestValidationFilter(HardeningProperties properties, MeterRegistry meterRegistry) {
        this.properties = properties != null ? properties : new HardeningProperties();
        this.meterRegistry = meterRegistry;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        long startNs = System.nanoTime();
        String correlationId = request.getHeader("X-Correlation-Id");
        if (correlationId == null || correlationId.isBlank() || correlationId.length() > 100) {
            correlationId = UUID.randomUUID().toString();
        }
        MDC.put("traceId", correlationId);
        response.setHeader("X-Correlation-Id", correlationId);

        String path = request.getRequestURI() != null ? request.getRequestURI() : "";
        String method = request.getMethod() != null ? request.getMethod() : "GET";

        // Prevent shared caches from storing private or tenant-scoped responses
        if (path.startsWith("/api/v1/") && !path.contains("/public")) {
            response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, private");
            response.setHeader("Pragma", "no-cache");
        } else if (path.contains("/public")) {
            response.setHeader("Cache-Control", "public, max-age=60");
        }

        try {
            // 1. Strict pagination ceiling
            int maxPageSize = properties.getRequestValidation().getMaxPageSize();
            String sizeParam = request.getParameter("size");
            String limitParam = request.getParameter("limit");
            if (exceedsPageSize(sizeParam, maxPageSize) || exceedsPageSize(limitParam, maxPageSize)) {
                writeProblemResponse(
                    response,
                    HttpServletResponse.SC_BAD_REQUEST,
                    "https://echoarchive.local/errors/pagination-limit",
                    "Pagination Limit Exceeded",
                    "Requested page size exceeds configured maximum of " + maxPageSize
                );
                return;
            }

            // 2. Category-scoped rate limiting
            if (properties.getRateLimit().isEnabled() && path.startsWith("/api/")) {
                RateLimitRule rule = resolveRule(path, method);
                String actorKey = resolveActorKey(request);
                String bucketKey = rule.category() + ":" + actorKey;
                long windowEpoch = Instant.now().getEpochSecond() / rule.windowSeconds();

                WindowCounter counter = windows.compute(bucketKey, (k, existing) -> {
                    if (existing == null || existing.windowEpoch() != windowEpoch) {
                        return new WindowCounter(windowEpoch, new AtomicInteger(1));
                    }
                    existing.count().incrementAndGet();
                    return existing;
                });

                int current = counter.count().get();
                int remaining = Math.max(0, rule.limit() - current);
                response.setHeader("X-RateLimit-Limit", String.valueOf(rule.limit()));
                response.setHeader("X-RateLimit-Remaining", String.valueOf(remaining));

                if (current > rule.limit()) {
                    recordMetric("echoarchive.security.rate_limit_exceeded", rule.category());
                    response.setHeader("Retry-After", String.valueOf(rule.windowSeconds()));
                    writeProblemResponse(
                        response,
                        429,
                        "https://echoarchive.local/errors/rate-limit-exceeded",
                        "Rate Limit Exceeded",
                        "Too many " + rule.category() + " requests; retry after " + rule.windowSeconds() + "s"
                    );
                    return;
                }
            }

            filterChain.doFilter(request, response);
        } finally {
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs);
            recordApiTiming(path, method, response.getStatus(), durationMs);
            if (properties.getObservability().isStructuredLoggingEnabled() && path.startsWith("/api/")) {
                String safePath = SensitiveLogRedactor.redact(path);
                log.info(
                    "{\"timestamp\":\"{}\",\"service\":\"echoarchive-api\",\"traceId\":\"{}\",\"method\":\"{}\",\"path\":\"{}\",\"status\":{},\"durationMs\":{}}",
                    Instant.now(), correlationId, method, safePath, response.getStatus(), durationMs
                );
            }
            MDC.remove("traceId");
        }
    }

    public void clearBuckets() {
        windows.clear();
    }

    private boolean exceedsPageSize(String rawParam, int maxAllowed) {
        if (rawParam == null || rawParam.isBlank()) {
            return false;
        }
        try {
            int val = Integer.parseInt(rawParam.trim());
            return val < 1 || val > maxAllowed;
        } catch (NumberFormatException ex) {
            return true;
        }
    }

    private RateLimitRule resolveRule(String path, String method) {
        var rl = properties.getRateLimit();
        if (path.startsWith("/api/v1/auth/")) {
            return new RateLimitRule("AUTH", rl.getAuthPerMinute(), 60);
        }
        if (path.contains("/exports") || path.contains("/reports")) {
            return new RateLimitRule("EXPORT", rl.getExportPerHour(), 3600);
        }
        if (path.startsWith("/api/v1/ai/") || path.startsWith("/api/v1/discovery-intelligence/")) {
            return new RateLimitRule("AI", rl.getAiPerMinute(), 60);
        }
        if (path.contains("/upload/initiate") || path.contains("/media/upload")) {
            return new RateLimitRule("UPLOAD", rl.getUploadPerMinute(), 60);
        }
        if (path.startsWith("/api/v1/search/")) {
            return new RateLimitRule("SEARCH", rl.getSearchPerMinute(), 60);
        }
        if ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method)
            || "PATCH".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method)) {
            return new RateLimitRule("WRITE", rl.getWritePerMinute(), 60);
        }
        return new RateLimitRule("READ", rl.getReadPerMinute(), 60);
    }

    private String resolveActorKey(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getName() != null && !"anonymousUser".equals(auth.getName())) {
            return "user:" + auth.getName();
        }
        String apiKey = request.getHeader("X-API-Key");
        if (apiKey != null && !apiKey.isBlank()) {
            return "key:" + Integer.toHexString(apiKey.hashCode());
        }
        return "ip:" + (request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown");
    }

    private void recordMetric(String name, String category) {
        if (meterRegistry != null) {
            meterRegistry.counter(name, "category", category).increment();
        }
    }

    private void recordApiTiming(String path, String method, int status, long durationMs) {
        if (meterRegistry == null || !path.startsWith("/api/")) {
            return;
        }
        meterRegistry.timer("echoarchive.api.requests", "method", method, "status", String.valueOf(status))
            .record(durationMs, TimeUnit.MILLISECONDS);
        if (status == 401 || status == 403) {
            meterRegistry.counter("echoarchive.security.auth_denials", "status", String.valueOf(status)).increment();
        }
    }

    private void writeProblemResponse(
        HttpServletResponse response,
        int status,
        String type,
        String title,
        String detail
    ) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.getWriter().write(
            "{\"type\":\"" + type + "\",\"title\":\"" + title + "\",\"status\":" + status + ",\"detail\":\"" + detail + "\"}"
        );
    }

    private record RateLimitRule(String category, int limit, long windowSeconds) {}
}
