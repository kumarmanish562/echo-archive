package com.echoarchive.search;

import com.echoarchive.search.domain.service.UnicodeTextNormalizer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UnicodeTextNormalizerTest {

    private final UnicodeTextNormalizer normalizer = new UnicodeTextNormalizer();

    @Test
    void normalizesDecomposedUnicodeToNfcWhilePreservingIndicText() {
        // Decomposed Devanagari + curly quotes + zero-width BOM + multiple spaces
        String nfd = "\uFEFF\u201Cक\u093C\u201D   छत्तीसगढ़ी\u200Dलोकगीत\r\n\r\n\r\n   भाग  1 ";
        String normalized = normalizer.normalize(nfd);

        assertFalse(normalized.contains("\uFEFF"));
        assertTrue(normalized.contains("\"क़\""));
        assertTrue(normalized.contains("छत्तीसगढ़ी\u200Dलोकगीत"));
        assertTrue(normalized.contains("\n\nभाग 1"));
        assertEquals(UnicodeTextNormalizer.VERSION, normalizer.version());
    }

    @Test
    void computesDeterministicSha256() {
        String h1 = normalizer.sha256("छत्तीसगढ़ी लोकगीत");
        String h2 = normalizer.sha256("छत्तीसगढ़ी लोकगीत");
        String h3 = normalizer.sha256("different");

        assertEquals(64, h1.length());
        assertEquals(h1, h2);
        assertNotEquals(h1, h3);
    }

    @Test
    void handlesNullAndBlankGracefully() {
        assertEquals("", normalizer.normalize(null));
        assertEquals("", normalizer.normalize("   \t\n  "));
    }
}
