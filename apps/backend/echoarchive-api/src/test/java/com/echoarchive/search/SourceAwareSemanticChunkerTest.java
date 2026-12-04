package com.echoarchive.search;

import com.echoarchive.search.domain.model.*;
import com.echoarchive.search.domain.service.SourceAwareSemanticChunker;
import com.echoarchive.search.domain.service.UnicodeTextNormalizer;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SourceAwareSemanticChunkerTest {

    private final UnicodeTextNormalizer normalizer = new UnicodeTextNormalizer();
    private final SourceAwareSemanticChunker chunker = new SourceAwareSemanticChunker(normalizer);

    @Test
    void chunksDescriptionsByParagraphsWithoutArbitrarySlicing() {
        String p1 = "First paragraph describing Bastar bronze bell-metal craft (Dhokra) from Chhattisgarh.";
        String p2 = "A".repeat(850);
        String p3 = "Third paragraph describing ceremonial heritage context.";
        KnowledgeDocument doc = baseDoc(KnowledgeSourceType.ARCHIVE_DESCRIPTION, p1 + "\n\n" + p2 + "\n\n" + p3, Map.of());

        List<KnowledgeChunk> chunks = chunker.chunk(doc);

        assertTrue(chunks.size() >= 2);
        assertEquals(ChunkType.PARAGRAPH, chunks.get(0).chunkType());
        assertNotNull(chunks.get(0).paragraphIndex());
        assertEquals(doc.sourceId(), chunks.get(0).sourceId());
        assertEquals(doc.sourceVersion(), chunks.get(0).sourceVersion());
    }

    @Test
    void chunksPdfByPageMarkersWithExactPageReferenceAnchors() {
        String pdfText = "[Page 1]\nIntroduction to Gond painting traditions.\n[Page 2]\nNatural mineral pigments used in Mandla.";
        KnowledgeDocument doc = baseDoc(KnowledgeSourceType.PDF_DOCUMENT, pdfText, Map.of());

        List<KnowledgeChunk> chunks = chunker.chunk(doc);

        assertEquals(2, chunks.size());
        assertEquals(ChunkType.PDF_PAGE, chunks.get(0).chunkType());
        assertEquals(1, chunks.get(0).pageNumber());
        assertEquals("#page=1", chunks.get(0).toSourceReference().deepLinkAnchor());
        assertEquals(2, chunks.get(1).pageNumber());
        assertEquals("#page=2", chunks.get(1).toSourceReference().deepLinkAnchor());
    }

    @Test
    void chunksMediaTranscriptByTimestampWindows() {
        String timed = "[0-15000ms] [Elder] Our village preserves the harvest song.\n"
            + "[15000-35000ms] [Elder] We sing it during Pola festival.\n"
            + "[50000-70000ms] [Interviewer] When did you first learn it?";
        KnowledgeDocument doc = baseDoc(KnowledgeSourceType.MEDIA_TRANSCRIPT, timed, Map.of());

        List<KnowledgeChunk> chunks = chunker.chunk(doc);

        assertEquals(2, chunks.size());
        assertEquals(ChunkType.AUDIO_VIDEO_WINDOW, chunks.get(0).chunkType());
        assertEquals(0L, chunks.get(0).startTimeMs());
        assertEquals(35000L, chunks.get(0).endTimeMs());
        assertEquals("#t=0.0", chunks.get(0).toSourceReference().deepLinkAnchor());
        assertEquals(50000L, chunks.get(1).startTimeMs());
        assertEquals("#t=50.0", chunks.get(1).toSourceReference().deepLinkAnchor());
    }

    @Test
    void chunksTranscriptionBySegmentsPreservingSegmentIdAndSpeaker() {
        UUID seg1 = UUID.randomUUID();
        UUID seg2 = UUID.randomUUID();
        KnowledgeDocument doc = baseDoc(
            KnowledgeSourceType.TRANSCRIPTION_SEGMENT,
            "Segment one\nSegment two",
            Map.of("segments", List.of(
                Map.of("segmentId", seg1.toString(), "startTimeMs", 1200L, "endTimeMs", 4500L, "text", "सरगुजा लोक नृत्य", "speakerLabel", "Narrator A"),
                Map.of("segmentId", seg2.toString(), "startTimeMs", 4600L, "endTimeMs", 9000L, "text", "Karma festival dance", "speakerLabel", "Narrator B")
            ))
        );

        List<KnowledgeChunk> chunks = chunker.chunk(doc);

        assertEquals(2, chunks.size());
        assertEquals(ChunkType.TRANSCRIPTION_SEGMENT, chunks.get(0).chunkType());
        assertEquals(seg1, chunks.get(0).segmentId());
        assertEquals("Narrator A", chunks.get(0).speakerLabel());
        assertEquals(1200L, chunks.get(0).startTimeMs());
    }

    @Test
    void chunksTerminologyAsCohesiveEntryAndVerificationByClaim() {
        KnowledgeDocument termDoc = baseDoc(KnowledgeSourceType.TERMINOLOGY_ENTRY, "सोहर\nDefinition: Traditional birth song.", Map.of());
        List<KnowledgeChunk> termChunks = chunker.chunk(termDoc);
        assertEquals(1, termChunks.size());
        assertEquals(ChunkType.TERMINOLOGY_ENTRY, termChunks.get(0).chunkType());
        assertEquals(termDoc.sourceId(), termChunks.get(0).termId());

        UUID claimId = UUID.randomUUID();
        KnowledgeDocument verDoc = baseDoc(KnowledgeSourceType.VERIFICATION_ASSESSMENT, "Verified Claim: Recorded in 1962.", Map.of("claimId", claimId.toString()));
        List<KnowledgeChunk> verChunks = chunker.chunk(verDoc);
        assertEquals(1, verChunks.size());
        assertEquals(ChunkType.VERIFICATION_CLAIM, verChunks.get(0).chunkType());
        assertEquals(claimId, verChunks.get(0).claimId());
    }

    private KnowledgeDocument baseDoc(KnowledgeSourceType type, String raw, Map<String, Object> metadata) {
        return new KnowledgeDocument(
            UUID.randomUUID(),
            UUID.randomUUID(),
            type,
            UUID.randomUUID(),
            2,
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            "hi",
            "Sample Title",
            "Sample Title",
            raw,
            normalizer.normalize(raw),
            normalizer.sha256(raw),
            normalizer.version(),
            "PUBLIC",
            "PUBLISHED",
            KnowledgeDocument.EligibilityStatus.ELIGIBLE,
            ProvenanceSummary.empty(),
            metadata,
            Instant.now(),
            Instant.now()
        );
    }
}
