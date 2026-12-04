package com.echoarchive.search.domain.service;

import com.echoarchive.search.domain.port.TextNormalizer;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * Unicode-safe normalizer (NFC) that preserves Indic/Arabic joiners (ZWNJ/ZWJ),
 * cleans control characters and smart punctuation, and normalizes whitespace.
 */
@Component
public class UnicodeTextNormalizer implements TextNormalizer {

    public static final String VERSION = "unicode-nfc-v1";

    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\p{Cc}&&[^\\n\\t]]");
    private static final Pattern INVISIBLE_NOISE = Pattern.compile("[\\uFEFF\\u00AD\\u200B]");
    private static final Pattern MULTI_SPACES = Pattern.compile("[ \\t\\x0B\\f]+");
    private static final Pattern SPACES_AROUND_NEWLINES = Pattern.compile("[ \\t]*\\n[ \\t]*");
    private static final Pattern MULTI_NEWLINES = Pattern.compile("\\n{3,}");

    @Override
    public String version() {
        return VERSION;
    }

    @Override
    public String normalize(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return "";
        }
        String nfc = Normalizer.normalize(rawText, Normalizer.Form.NFC);
        String lineEndingsNormalized = nfc
            .replace("\r\n", "\n")
            .replace('\r', '\n');
        String withoutNoise = INVISIBLE_NOISE.matcher(lineEndingsNormalized).replaceAll("");
        String withoutControls = CONTROL_CHARS.matcher(withoutNoise).replaceAll(" ");
        String unifiedQuotes = withoutControls
            .replace('\u2018', '\'')
            .replace('\u2019', '\'')
            .replace('\u201C', '"')
            .replace('\u201D', '"')
            .replace('\u2013', '-')
            .replace('\u2014', '-');
        String collapsedSpaces = MULTI_SPACES.matcher(unifiedQuotes).replaceAll(" ");
        String cleanNewlines = SPACES_AROUND_NEWLINES.matcher(collapsedSpaces).replaceAll("\n");
        String collapsedNewlines = MULTI_NEWLINES.matcher(cleanNewlines).replaceAll("\n\n");
        return collapsedNewlines.trim();
    }

    @Override
    public String sha256(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((text == null ? "" : text).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }
}
