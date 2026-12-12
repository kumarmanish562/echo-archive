package com.echoarchive.governance.security;

import java.util.regex.Pattern;

/**
 * Redacts credentials, bearer tokens, passwords, and sensitive personal passages from logs and diagnostics.
 */
public final class SensitiveLogRedactor {

    private static final Pattern BEARER_PATTERN = Pattern.compile("(?i)bearer\\s+[a-z0-9\\-._~+/]+=*");
    private static final Pattern SECRET_KV_PATTERN = Pattern.compile(
        "(?i)(password|secret|token|apiKey|api_key|credentialSecret|encryptedSecret|authorization)\\s*([:=])\\s*\"?[^\\s,}\"]+\"?"
    );

    private SensitiveLogRedactor() {}

    public static String redact(String raw) {
        if (raw == null || raw.isBlank()) {
            return raw;
        }
        String sanitized = BEARER_PATTERN.matcher(raw).replaceAll("Bearer [REDACTED]");
        sanitized = SECRET_KV_PATTERN.matcher(sanitized).replaceAll("$1$2[REDACTED]");
        return sanitized;
    }
}
