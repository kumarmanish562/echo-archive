package com.echoarchive.search.domain.service;

import com.echoarchive.search.domain.model.*;
import com.echoarchive.search.domain.port.SemanticChunker;
import com.echoarchive.search.domain.port.TextNormalizer;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Source-aware chunker preserving structural boundaries without arbitrary slicing.
 */
@Component
public class SourceAwareSemanticChunker implements SemanticChunker {

    public static final String VERSION = "source-aware-v1";
    private static final int MAX_CHUNK_CHARS = 1800;
    private static final int TARGET_PARAGRAPH_MERGE_CHARS = 900;
    private static final long AUDIO_WINDOW_MS = 45_000L;

    private static final Pattern PAGE_MARKER = Pattern.compile("(?m)^\\[Page\\s+(\\d+)]\\s*$");
    private static final Pattern TIMESTAMP_LINE = Pattern.compile("^\\[(\\d+)-(\\d+)ms](?:\\s*\\[([^]]+)])?\\s*(.*)$");

    private final TextNormalizer normalizer;

    public SourceAwareSemanticChunker(TextNormalizer normalizer) {
        this.normalizer = normalizer;
    }

    @Override
    public String version() {
        return VERSION;
    }

    @Override
    public List<KnowledgeChunk> chunk(KnowledgeDocument doc) {
        if (doc.rawContent() == null || doc.rawContent().isBlank()) {
            return List.of();
        }
        return switch (doc.sourceType()) {
            case ARCHIVE_DESCRIPTION -> chunkByParagraphs(doc);
            case PDF_DOCUMENT -> chunkByPdfPages(doc);
            case MEDIA_TRANSCRIPT -> chunkByMediaTimestamps(doc);
            case TRANSCRIPTION_SEGMENT -> chunkByTranscriptionSegments(doc);
            case TERMINOLOGY_ENTRY -> chunkAsSingleEntry(doc, ChunkType.TERMINOLOGY_ENTRY);
            case VERIFICATION_ASSESSMENT -> chunkByVerificationClaims(doc);
            case TRANSLATION -> chunkByParagraphsWithType(doc, ChunkType.TRANSLATION_UNIT);
        };
    }

    private List<KnowledgeChunk> chunkByParagraphs(KnowledgeDocument doc) {
        return chunkByParagraphsWithType(doc, ChunkType.PARAGRAPH);
    }

    private List<KnowledgeChunk> chunkByParagraphsWithType(KnowledgeDocument doc, ChunkType chunkType) {
        String[] paragraphs = doc.rawContent().split("\\n\\s*\\n");
        List<KnowledgeChunk> chunks = new ArrayList<>();
        StringBuilder currentRaw = new StringBuilder();
        int startParagraphIdx = 0;

        for (int i = 0; i < paragraphs.length; i++) {
            String para = paragraphs[i].trim();
            if (para.isEmpty()) {
                continue;
            }
            if (currentRaw.length() > 0 && currentRaw.length() + para.length() + 2 > TARGET_PARAGRAPH_MERGE_CHARS) {
                chunks.addAll(splitIfOversized(doc, chunks.size(), chunkType, currentRaw.toString(), null, null, null, null, startParagraphIdx, null, null, null));
                currentRaw.setLength(0);
                startParagraphIdx = i;
            }
            if (currentRaw.length() > 0) {
                currentRaw.append("\n\n");
            } else {
                startParagraphIdx = i;
            }
            currentRaw.append(para);
        }
        if (currentRaw.length() > 0) {
            chunks.addAll(splitIfOversized(doc, chunks.size(), chunkType, currentRaw.toString(), null, null, null, null, startParagraphIdx, null, null, null));
        }
        return chunks;
    }

    private List<KnowledgeChunk> chunkByPdfPages(KnowledgeDocument doc) {
        String content = doc.rawContent();
        List<KnowledgeChunk> chunks = new ArrayList<>();

        if (content.contains("\f")) {
            String[] pages = content.split("\\f");
            for (int i = 0; i < pages.length; i++) {
                String pageText = pages[i].trim();
                if (!pageText.isEmpty()) {
                    chunks.addAll(splitIfOversized(doc, chunks.size(), ChunkType.PDF_PAGE, pageText, i + 1, null, null, null, null, null, null, null));
                }
            }
            return chunks;
        }

        Matcher matcher = PAGE_MARKER.matcher(content);
        List<int[]> boundaries = new ArrayList<>();
        List<Integer> pageNumbers = new ArrayList<>();
        while (matcher.find()) {
            boundaries.add(new int[]{matcher.start(), matcher.end()});
            pageNumbers.add(Integer.parseInt(matcher.group(1)));
        }

        if (boundaries.isEmpty()) {
            return splitIfOversized(doc, 0, ChunkType.PDF_PAGE, content, 1, null, null, null, null, null, null, null);
        }

        for (int i = 0; i < boundaries.size(); i++) {
            int textStart = boundaries.get(i)[1];
            int textEnd = (i + 1 < boundaries.size()) ? boundaries.get(i + 1)[0] : content.length();
            String pageText = content.substring(textStart, textEnd).trim();
            if (!pageText.isEmpty()) {
                chunks.addAll(splitIfOversized(doc, chunks.size(), ChunkType.PDF_PAGE, pageText, pageNumbers.get(i), null, null, null, null, null, null, null));
            }
        }
        return chunks;
    }

    private List<KnowledgeChunk> chunkByMediaTimestamps(KnowledgeDocument doc) {
        List<TimedSegment> timed = parseTimedLines(doc);
        if (timed.isEmpty()) {
            Long startMs = asLong(doc.metadata().get("startTimeMs"));
            Long endMs = asLong(doc.metadata().get("endTimeMs"));
            String speaker = asString(doc.metadata().get("speakerLabel"));
            return splitIfOversized(doc, 0, ChunkType.AUDIO_VIDEO_WINDOW, doc.rawContent(), null, startMs != null ? startMs : 0L, endMs, null, null, speaker, null, null);
        }

        List<KnowledgeChunk> chunks = new ArrayList<>();
        StringBuilder buffer = new StringBuilder();
        long windowStart = timed.get(0).startMs();
        long windowEnd = timed.get(0).endMs();
        String speaker = timed.get(0).speaker();

        for (TimedSegment seg : timed) {
            boolean exceedsWindow = (seg.endMs() - windowStart) > AUDIO_WINDOW_MS || (buffer.length() + seg.text().length() > MAX_CHUNK_CHARS);
            if (buffer.length() > 0 && exceedsWindow) {
                chunks.add(buildChunk(doc, chunks.size(), ChunkType.AUDIO_VIDEO_WINDOW, buffer.toString().trim(), null, windowStart, windowEnd, null, null, speaker, null, null));
                buffer.setLength(0);
                windowStart = seg.startMs();
                speaker = seg.speaker();
            }
            if (buffer.length() > 0) {
                buffer.append(' ');
            }
            buffer.append(seg.text());
            windowEnd = Math.max(windowEnd, seg.endMs());
        }
        if (buffer.length() > 0) {
            chunks.add(buildChunk(doc, chunks.size(), ChunkType.AUDIO_VIDEO_WINDOW, buffer.toString().trim(), null, windowStart, windowEnd, null, null, speaker, null, null));
        }
        return chunks;
    }

    @SuppressWarnings("unchecked")
    private List<KnowledgeChunk> chunkByTranscriptionSegments(KnowledgeDocument doc) {
        Object segmentsObj = doc.metadata().get("segments");
        if (segmentsObj instanceof List<?> rawList && !rawList.isEmpty()) {
            List<KnowledgeChunk> chunks = new ArrayList<>();
            for (Object item : rawList) {
                if (item instanceof Map<?, ?> map) {
                    String text = Objects.toString(map.get("text"), "").trim();
                    if (text.isEmpty()) continue;
                    UUID segmentId = map.get("segmentId") != null ? UUID.fromString(map.get("segmentId").toString()) : null;
                    Long startMs = asLong(map.get("startTimeMs"));
                    Long endMs = asLong(map.get("endTimeMs"));
                    String speaker = asString(map.get("speakerLabel"));
                    chunks.add(buildChunk(doc, chunks.size(), ChunkType.TRANSCRIPTION_SEGMENT, text, null, startMs, endMs, segmentId, null, speaker, null, null));
                }
            }
            if (!chunks.isEmpty()) {
                return chunks;
            }
        }
        UUID segmentId = doc.metadata().get("segmentId") != null ? UUID.fromString(doc.metadata().get("segmentId").toString()) : doc.sourceId();
        Long startMs = asLong(doc.metadata().get("startTimeMs"));
        Long endMs = asLong(doc.metadata().get("endTimeMs"));
        String speaker = asString(doc.metadata().get("speakerLabel"));
        return List.of(buildChunk(doc, 0, ChunkType.TRANSCRIPTION_SEGMENT, doc.rawContent(), null, startMs, endMs, segmentId, null, speaker, null, null));
    }

    private List<KnowledgeChunk> chunkAsSingleEntry(KnowledgeDocument doc, ChunkType type) {
        UUID termId = type == ChunkType.TERMINOLOGY_ENTRY ? doc.sourceId() : null;
        return List.of(buildChunk(doc, 0, type, doc.rawContent().trim(), null, null, null, null, null, null, null, termId));
    }

    private List<KnowledgeChunk> chunkByVerificationClaims(KnowledgeDocument doc) {
        UUID claimId = doc.metadata().get("claimId") != null
            ? UUID.fromString(doc.metadata().get("claimId").toString())
            : doc.sourceId();
        return splitIfOversized(doc, 0, ChunkType.VERIFICATION_CLAIM, doc.rawContent(), null, null, null, null, null, null, claimId, null);
    }

    private List<KnowledgeChunk> splitIfOversized(
        KnowledgeDocument doc,
        int baseIndex,
        ChunkType chunkType,
        String rawText,
        Integer pageNumber,
        Long startTimeMs,
        Long endTimeMs,
        UUID segmentId,
        Integer paragraphIndex,
        String speakerLabel,
        UUID claimId,
        UUID termId
    ) {
        String trimmed = rawText.trim();
        if (trimmed.length() <= MAX_CHUNK_CHARS) {
            return List.of(buildChunk(doc, baseIndex, chunkType, trimmed, pageNumber, startTimeMs, endTimeMs, segmentId, paragraphIndex, speakerLabel, claimId, termId));
        }
        List<KnowledgeChunk> result = new ArrayList<>();
        String[] sentences = trimmed.split("(?<=[.!?\\u0964])\\s+");
        StringBuilder current = new StringBuilder();
        int idx = baseIndex;
        for (String sentence : sentences) {
            if (current.length() > 0 && current.length() + sentence.length() + 1 > MAX_CHUNK_CHARS) {
                result.add(buildChunk(doc, idx++, chunkType, current.toString().trim(), pageNumber, startTimeMs, endTimeMs, segmentId, paragraphIndex, speakerLabel, claimId, termId));
                current.setLength(0);
            }
            if (current.length() > 0) {
                current.append(' ');
            }
            current.append(sentence);
        }
        if (current.length() > 0) {
            result.add(buildChunk(doc, idx, chunkType, current.toString().trim(), pageNumber, startTimeMs, endTimeMs, segmentId, paragraphIndex, speakerLabel, claimId, termId));
        }
        return result;
    }

    private KnowledgeChunk buildChunk(
        KnowledgeDocument doc,
        int chunkIndex,
        ChunkType chunkType,
        String originalExcerpt,
        Integer pageNumber,
        Long startTimeMs,
        Long endTimeMs,
        UUID segmentId,
        Integer paragraphIndex,
        String speakerLabel,
        UUID claimId,
        UUID termId
    ) {
        String normalized = normalizer.normalize(originalExcerpt);
        String chunkHash = normalizer.sha256(doc.sourceType() + ":" + doc.sourceId() + ":" + chunkIndex + ":" + normalized);
        int tokens = Math.max(1, normalized.split("\\s+").length);
        return new KnowledgeChunk(
            UUID.randomUUID(),
            doc.indexVersionId(),
            doc.id(),
            doc.sourceType(),
            doc.sourceId(),
            doc.sourceVersion(),
            doc.archiveRecordId(),
            doc.collectionId(),
            doc.organizationId(),
            doc.categoryId(),
            doc.languageCode(),
            chunkIndex,
            chunkType,
            doc.title(),
            originalExcerpt,
            normalized,
            chunkHash,
            tokens,
            pageNumber,
            startTimeMs,
            endTimeMs,
            segmentId,
            paragraphIndex,
            speakerLabel,
            claimId,
            termId,
            doc.provenanceSummary(),
            doc.metadata(),
            Instant.now()
        );
    }

    private List<TimedSegment> parseTimedLines(KnowledgeDocument doc) {
        List<TimedSegment> list = new ArrayList<>();
        for (String line : doc.rawContent().split("\\n")) {
            Matcher m = TIMESTAMP_LINE.matcher(line.trim());
            if (m.matches()) {
                long start = Long.parseLong(m.group(1));
                long end = Long.parseLong(m.group(2));
                String speaker = m.group(3);
                String text = m.group(4);
                if (!text.isBlank()) {
                    list.add(new TimedSegment(start, end, speaker, text.trim()));
                }
            }
        }
        return list;
    }

    private Long asLong(Object value) {
        if (value instanceof Number num) return num.longValue();
        if (value instanceof String str && !str.isBlank()) {
            try { return Long.parseLong(str); } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    private String asString(Object value) {
        return value != null ? value.toString() : null;
    }

    private record TimedSegment(long startMs, long endMs, String speaker, String text) {}
}
