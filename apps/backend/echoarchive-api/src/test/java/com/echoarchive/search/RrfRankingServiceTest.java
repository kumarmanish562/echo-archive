package com.echoarchive.search;

import com.echoarchive.search.domain.model.*;
import com.echoarchive.search.domain.service.RrfRankingService;
import com.echoarchive.search.domain.service.RrfRankingService.RankedCandidate;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RrfRankingServiceTest {

    private final RrfRankingService rankingService = new RrfRankingService();

    @Test
    void reciprocalRankFusionBoostsOverlapAndDeduplicatesAndGroupsByRecord() {
        UUID recordA = UUID.randomUUID();
        UUID recordB = UUID.randomUUID();
        UUID chunkA1 = UUID.randomUUID();
        UUID chunkA1Dup = UUID.randomUUID();
        UUID chunkB1 = UUID.randomUUID();

        SearchHit hitA1 = hit(chunkA1, recordA, "Bastar Dhokra bell metal tradition.");
        SearchHit hitA1Dup = hit(chunkA1Dup, recordA, "Bastar Dhokra bell-metal tradition!");
        SearchHit hitB1 = hit(chunkB1, recordB, "Pandvani oral narrative from Chhattisgarh.");

        List<RankedCandidate> keyword = List.of(
            new RankedCandidate(hitB1, 1.9),
            new RankedCandidate(hitA1, 1.5),
            new RankedCandidate(hitA1Dup, 1.4)
        );
        List<RankedCandidate> semantic = List.of(
            new RankedCandidate(hitA1, 0.92),
            new RankedCandidate(hitA1Dup, 0.90)
        );

        List<SearchHit> fused = rankingService.fuse(keyword, semantic, SearchMode.HYBRID, 60);

        // chunkA1 appears in both lists -> higher RRF score than chunkB1 (only in keyword)
        // chunkA1Dup suppressed as near-duplicate of chunkA1 on same record
        assertEquals(2, fused.size());
        assertEquals(chunkA1, fused.get(0).chunkId());
        assertEquals(List.of("KEYWORD", "SEMANTIC"), fused.get(0).matchedModes());
        assertEquals(chunkB1, fused.get(1).chunkId());

        List<GroupedSearchResult> groups = rankingService.groupByRecord(fused, 3);
        assertEquals(2, groups.size());
        assertEquals(recordA, groups.get(0).archiveRecordId());
    }

    private SearchHit hit(UUID chunkId, UUID recordId, String excerpt) {
        return new SearchHit(
            chunkId, UUID.randomUUID(), KnowledgeSourceType.ARCHIVE_DESCRIPTION, recordId, 1,
            recordId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "en",
            ChunkType.PARAGRAPH, "Heritage Record", excerpt, excerpt, 0.0, null, null, null, null,
            List.of(),
            new SourceReference(KnowledgeSourceType.ARCHIVE_DESCRIPTION, recordId, 1, recordId, null, UUID.randomUUID(), "en", null, null, null, null, 0, null, null, null, "#p=0"),
            ProvenanceSummary.empty()
        );
    }
}
