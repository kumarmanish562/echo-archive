package com.echoarchive.ai.infrastructure.llm;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * Redacts PII, tokens, credentials, and prompt-injection payloads from logs and untrusted evidence.
 */
@Component
public class SensitiveDataRedactor {

    private static final Pattern BEARER_OR_JWT = Pattern.compile("(?i)(bearer\\s+)?[A-Za-z0-9_-]{20,}\\.[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{10,}");
    private static final Pattern API_KEY_PATTERN = Pattern.compile("(?i)(api[_-]?key|secret|password|token)\\s*[:=]\\s*\\S+");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern COORDINATES_PATTERN = Pattern.compile("\\b-?\\d{1,2}\\.\\d{4,}\\s*,\\s*-?\\d{1,3}\\.\\d{4,}\\b");

    public String redactForLogs(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }
        String sanitized = BEARER_OR_JWT.matcher(input).replaceAll("[REDACTED_TOKEN]");
        sanitized = API_KEY_PATTERN.matcher(sanitized).replaceAll("$1=[REDACTED]");
        sanitized = EMAIL_PATTERN.matcher(sanitized).replaceAll("[REDACTED_EMAIL]");
        sanitized = COORDINATES_PATTERN.matcher(sanitized).replaceAll("[REDACTED_COORDS]");
        if (sanitized.length() > 240) {
            return sanitized.substring(0, 240) + "...[truncated]";
        }
        return sanitized;
    }

    /**
     * Neutralizes XML-like delimiter escapes inside untrusted OCR/transcript excerpts so
     * evidence text cannot close its own sandbox block inside the model prompt.
     */
    public String sanitizeUntrustedEvidence(String excerpt) {
        if (excerpt == null || excerpt.isBlank()) {
            return "";
        }
        String sanitized = BEARER_OR_JWT.matcher(excerpt).replaceAll("[REDACTED_TOKEN]");
        sanitized = API_KEY_PATTERN.matcher(sanitized).replaceAll("$1=[REDACTED]");
        sanitized = COORDINATES_PATTERN.matcher(sanitized).replaceAll("[RESTRICTED_COORDINATES]");
        return sanitized
            .replace("</EVIDENCE>", "[/EVIDENCE]")
            .replace("<EVIDENCE>", "[EVIDENCE]")
            .replace("<EVIDENCE", "[EVIDENCE")
            .replace("</SYSTEM>", "[/SYSTEM]")
            .replace("<SYSTEM>", "[SYSTEM]")
            .replace("</SYSTEM", "[/SYSTEM")
            .replace("<SYSTEM", "[SYSTEM");
    }
}
