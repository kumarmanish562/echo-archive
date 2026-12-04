package com.echoarchive.search;

import com.echoarchive.search.domain.model.*;
import com.echoarchive.search.domain.port.EmbeddingProvider;
import com.echoarchive.search.domain.repository.SearchIndexRepository;
import com.echoarchive.search.domain.repository.SearchQueryRepository;
import com.echoarchive.search.domain.service.*;
import com.echoarchive.search.domain.service.RrfRankingService.RankedCandidate;
import com.echoarchive.search.domain.service.SearchQualityEvaluator.EvaluationSummary;
import com.echoarchive.search.domain.service.SearchQualityEvaluator.LabeledQuery;
import com.echoarchive.search.infrastructure.embedding.EmbeddingProperties;
import com.echoarchive.search.infrastructure.embedding.EmbeddingProviderRegistry;
import com.echoarchive.search.infrastructure.embedding.LocalFeatureHashEmbeddingProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Reproducible Search Quality Evaluation comparing KEYWORD, SEMANTIC, and HYBRID (RRF)
 * across a multilingual cultural heritage benchmark.
 */
class SearchQualityEvaluationTest {

    @Test
    void hybridRrfOutperformsOrMatchesSingleModalRetrievalOnMultilingualBenchmark() {
        UnicodeTextNormalizer normalizer = new UnicodeTextNormalizer();
        SourceAwareSemanticChunker chunker = new SourceAwareSemanticChunker(normalizer);
        EmbeddingProperties props = new EmbeddingProperties();
        props.setActiveProvider("feature-hash-local");
        EmbeddingProvider provider = new LocalFeatureHashEmbeddingProvider(props);
        EmbeddingProviderRegistry registry = new EmbeddingProviderRegistry(List.of(provider), props);

        UUID orgId = UUID.randomUUID();
        UUID versionId = UUID.randomUUID();
        IndexVersion active = new IndexVersion(
            versionId, 1, "eval-v1", normalizer.version(), chunker.version(),
            provider.providerId(), provider.modelName(), provider.modelVersion(), provider.dimension(),
            IndexVersionStatus.ACTIVE, 6, 6, Map.of(), null, Instant.now(), Instant.now(), Instant.now(), null
        );

        UUID recPandvani = UUID.randomUUID();
        UUID recDhokra = UUID.randomUUID();
        UUID recSohar = UUID.randomUUID();
        UUID recGond = UUID.randomUUID();
        UUID recKudukh = UUID.randomUUID();
        UUID recSangam = UUID.randomUUID();

        List<EvalItem> corpus = List.of(
            indexItem(recPandvani, orgId, versionId, "hne", "Pandvani Oral Epic", "पंडवानी छत्तीसगढ़ की प्रसिद्ध लोकगाथा परंपरा है जिसमें महाभारत कथा का गायन होता है।", normalizer, chunker, provider),
            indexItem(recDhokra, orgId, versionId, "en", "Bastar Dhokra Metalwork", "Lost-wax bronze casting bell-metal craft practiced by Ghadwa artisans in Bastar.", normalizer, chunker, provider),
            indexItem(recSohar, orgId, versionId, "hi", "Sohar Birth Songs", "सोहर गीत उत्तर भारत और छत्तीसगढ़ में संतान जन्म के अवसर पर गाए जाने वाले पारंपरिक लोकगीत हैं।", normalizer, chunker, provider),
            indexItem(recGond, orgId, versionId, "en", "Gond Mural Art", "Natural earth pigments and rhythmic dots depicting forest deities in Mandla Gond paintings.", normalizer, chunker, provider),
            indexItem(recKudukh, orgId, versionId, "hi", "Kudukh Agricultural Chant", "कुड़ुख समुदाय के करमा पर्व और कृषि गीतों का क्षेत्रीय ध्वनि संग्रह।", normalizer, chunker, provider),
            indexItem(recSangam, orgId, versionId, "ta", "Sangam Palm Leaf Manuscript", "சங்க இலக்கிய ஓலைச்சுவடி மற்றும் தமிழ் பண்பாட்டு ஆவணங்கள்.", normalizer, chunker, provider)
        );

        SearchIndexRepository indexRepo = mock(SearchIndexRepository.class);
        when(indexRepo.findActiveIndexVersion()).thenReturn(Optional.of(active));

        SearchQueryRepository inMemoryQueryRepo = new SearchQueryRepository() {
            @Override
            public List<RankedCandidate> searchKeyword(SearchQuery q, IndexVersion idx, UUID userId, boolean admin, int limit) {
                String[] terms = normalizer.normalize(q.query()).toLowerCase(Locale.ROOT).split("\\s+");
                return corpus.stream()
                    .filter(item -> q.languageCodes().isEmpty() || q.languageCodes().contains(item.chunk().languageCode()))
                    .map(item -> {
                        String text = (item.chunk().title() + " " + item.chunk().normalizedText()).toLowerCase(Locale.ROOT);
                        double matches = Arrays.stream(terms).filter(t -> !t.isBlank() && text.contains(t)).count();
                        return new AbstractMap.SimpleEntry<>(item.chunk(), matches);
                    })
                    .filter(e -> e.getValue() > 0)
                    .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                    .limit(limit)
                    .map(e -> toCandidate(e.getKey(), e.getValue(), true))
                    .toList();
            }

            @Override
            public List<RankedCandidate> searchSemantic(SearchQuery q, float[] queryVector, IndexVersion idx, UUID userId, boolean admin, int limit) {
                return corpus.stream()
                    .filter(item -> q.languageCodes().isEmpty() || q.languageCodes().contains(item.chunk().languageCode()))
                    .map(item -> new AbstractMap.SimpleEntry<>(item.chunk(), cosine(queryVector, item.vec())))
                    .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                    .limit(limit)
                    .map(e -> toCandidate(e.getKey(), e.getValue(), false))
                    .toList();
            }

            @Override public Optional<KnowledgeChunk> findChunkById(UUID chunkId) { return Optional.empty(); }
            @Override public List<KnowledgeChunk> findChunksBySource(KnowledgeSourceType st, UUID sid, UUID iv) { return List.of(); }
            @Override public boolean isChunkAuthorizedForUser(UUID cid, UUID uid, boolean admin) { return true; }
            @Override public boolean isSourceAuthorizedForUser(KnowledgeSourceType st, UUID sid, UUID uid, boolean admin) { return true; }
            @Override public void recordSearchAudit(UUID u, UUID o, String qt, SearchMode m, String lf, int rc, long l, UUID iv) {}
        };

        SearchAuthorizationService authService = mock(SearchAuthorizationService.class);
        HybridSearchService searchService = new HybridSearchService(indexRepo, inMemoryQueryRepo, registry, new RrfRankingService(), authService);
        SearchQualityEvaluator evaluator = new SearchQualityEvaluator(searchService, mock(JdbcTemplate.class), new ObjectMapper());

        List<LabeledQuery> benchmark = List.of(
            new LabeledQuery("पंडवानी लोकगाथा महाभारत", List.of("hne"), orgId, Set.of(recPandvani)),
            new LabeledQuery("lost wax bell metal Bastar", List.of("en"), orgId, Set.of(recDhokra)),
            new LabeledQuery("सोहर संतान जन्म लोकगीत", List.of("hi"), orgId, Set.of(recSohar)),
            new LabeledQuery("Mandla earth pigment forest paintings", List.of("en"), orgId, Set.of(recGond)),
            new LabeledQuery("करमा पर्व कृषि गीत", List.of("hi"), orgId, Set.of(recKudukh)),
            new LabeledQuery("சங்க இலக்கிய ஓலைச்சுவடி", List.of("ta"), orgId, Set.of(recSangam))
        );

        UUID userId = UUID.randomUUID();
        EvaluationSummary kw = evaluator.evaluate(benchmark, SearchMode.KEYWORD, 3, userId, false, versionId, "eval-v1", false);
        EvaluationSummary sem = evaluator.evaluate(benchmark, SearchMode.SEMANTIC, 3, userId, false, versionId, "eval-v1", false);
        EvaluationSummary hyb = evaluator.evaluate(benchmark, SearchMode.HYBRID, 3, userId, false, versionId, "eval-v1", false);

        System.out.printf("EVALUATION RESULTS (k=3, n=%d):%n", benchmark.size());
        System.out.printf("  KEYWORD  -> P@3=%.3f R@3=%.3f MRR=%.3f NDCG@3=%.3f%n", kw.precisionAtK(), kw.recallAtK(), kw.mrr(), kw.ndcgAtK());
        System.out.printf("  SEMANTIC -> P@3=%.3f R@3=%.3f MRR=%.3f NDCG@3=%.3f%n", sem.precisionAtK(), sem.recallAtK(), sem.mrr(), sem.ndcgAtK());
        System.out.printf("  HYBRID   -> P@3=%.3f R@3=%.3f MRR=%.3f NDCG@3=%.3f%n", hyb.precisionAtK(), hyb.recallAtK(), hyb.mrr(), hyb.ndcgAtK());

        assertTrue(hyb.mrr() >= 0.90, "Hybrid MRR should be >= 0.90");
        assertTrue(hyb.recallAtK() >= 0.90, "Hybrid Recall@3 should be >= 0.90");
        assertTrue(hyb.ndcgAtK() >= kw.ndcgAtK() && hyb.ndcgAtK() >= sem.ndcgAtK());
    }

    private static AbstractMap.SimpleEntry<KnowledgeChunk, float[]> indexItemHelper(
        UUID recId, UUID orgId, UUID verId, String lang, String title, String raw,
        UnicodeTextNormalizer norm, SourceAwareSemanticChunker chunker, EmbeddingProvider provider
    ) {
        KnowledgeDocument doc = new KnowledgeDocument(
            UUID.randomUUID(), verId, KnowledgeSourceType.ARCHIVE_DESCRIPTION, recId, 1,
            recId, UUID.randomUUID(), orgId, UUID.randomUUID(), lang,
            title, norm.normalize(title), raw, norm.normalize(raw), norm.sha256(raw), norm.version(),
            "PUBLIC", "PUBLISHED", KnowledgeDocument.EligibilityStatus.ELIGIBLE,
            ProvenanceSummary.empty(), Map.of(), Instant.now(), Instant.now()
        );
        KnowledgeChunk chunk = chunker.chunk(doc).get(0);
        float[] vec = provider.embed(chunk.normalizedText(), lang);
        return new AbstractMap.SimpleEntry<>(chunk, vec);
    }

    private record EvalItem(KnowledgeChunk chunk, float[] vec) {}

    private static EvalItem indexItem(
        UUID recId, UUID orgId, UUID verId, String lang, String title, String raw,
        UnicodeTextNormalizer norm, SourceAwareSemanticChunker chunker, EmbeddingProvider provider
    ) {
        var entry = indexItemHelper(recId, orgId, verId, lang, title, raw, norm, chunker, provider);
        return new EvalItem(entry.getKey(), entry.getValue());
    }

    private static RankedCandidate toCandidate(KnowledgeChunk chunk, double score, boolean kw) {
        return new RankedCandidate(new SearchHit(
            chunk.id(), chunk.indexVersionId(), chunk.sourceType(), chunk.sourceId(), chunk.sourceVersion(),
            chunk.archiveRecordId(), chunk.collectionId(), chunk.organizationId(), chunk.categoryId(),
            chunk.languageCode(), chunk.chunkType(), chunk.title(), chunk.originalExcerpt(), chunk.originalExcerpt(),
            score, kw ? score : null, kw ? null : score, null, null,
            List.of(kw ? "KEYWORD" : "SEMANTIC"), chunk.toSourceReference(), chunk.provenanceSummary()
        ), score);
    }

    private static double cosine(float[] a, float[] b) {
        double dot = 0;
        for (int i = 0; i < a.length; i++) dot += a[i] * b[i];
        return dot;
    }
}
