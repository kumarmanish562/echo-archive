package com.echoarchive.search;

import com.echoarchive.processing.domain.repository.OutboxRepository;
import com.echoarchive.search.domain.model.*;
import com.echoarchive.search.domain.port.KnowledgeSourceAdapter;
import com.echoarchive.search.domain.repository.IndexingJobRepository;
import com.echoarchive.search.domain.repository.SearchIndexRepository;
import com.echoarchive.search.domain.repository.SearchSourcePolicyRepository;
import com.echoarchive.search.domain.service.*;
import com.echoarchive.search.infrastructure.embedding.EmbeddingProperties;
import com.echoarchive.search.infrastructure.embedding.EmbeddingProviderRegistry;
import com.echoarchive.search.infrastructure.embedding.LocalFeatureHashEmbeddingProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class IndexingJobOrchestratorTest {

    private SearchIndexRepository indexRepository;
    private IndexingJobRepository jobRepository;
    private SearchSourcePolicyRepository policyRepository;
    private OutboxRepository outboxRepository;
    private KnowledgeSourceAdapter adapter;
    private IndexingJobOrchestrator orchestrator;

    private final UnicodeTextNormalizer normalizer = new UnicodeTextNormalizer();
    private final SourceAwareSemanticChunker chunker = new SourceAwareSemanticChunker(normalizer);

    @BeforeEach
    void setUp() {
        indexRepository = mock(SearchIndexRepository.class);
        jobRepository = mock(IndexingJobRepository.class);
        policyRepository = mock(SearchSourcePolicyRepository.class);
        outboxRepository = mock(OutboxRepository.class);
        adapter = mock(KnowledgeSourceAdapter.class);
        when(adapter.sourceType()).thenReturn(KnowledgeSourceType.ARCHIVE_DESCRIPTION);

        EmbeddingProperties props = new EmbeddingProperties();
        props.setActiveProvider("feature-hash-local");
        var provider = new LocalFeatureHashEmbeddingProvider(props);
        var registry = new EmbeddingProviderRegistry(List.of(provider), props);

        var pipeline = new KnowledgePipelineService(
            new IndexingEligibilityService(),
            normalizer,
            chunker,
            registry,
            indexRepository,
            policyRepository
        );

        orchestrator = new IndexingJobOrchestrator(
            List.of(adapter),
            pipeline,
            indexRepository,
            jobRepository,
            registry,
            normalizer,
            chunker,
            outboxRepository,
            new ObjectMapper()
        );
    }

    @Test
    void returnsExistingJobForDuplicateIdempotencyKey() {
        UUID jobId = UUID.randomUUID();
        IndexingJob existing = new IndexingJob(
            jobId, "idem-123", UUID.randomUUID(), IndexingJobType.FULL_REINDEX, null, null,
            null, IndexingJobStatus.COMPLETED, 1, 3, null, 5, 5, 0, 0, null,
            UUID.randomUUID(), Instant.now(), Instant.now(), Instant.now(), Instant.now()
        );
        when(jobRepository.findByIdempotencyKey("idem-123")).thenReturn(Optional.of(existing));

        IndexingJob result = orchestrator.triggerFullReindex(null, null, true, false, "idem-123", UUID.randomUUID());

        assertEquals(jobId, result.id());
        verify(indexRepository, never()).createIndexVersion(any());
        verify(jobRepository, never()).save(any());
    }

    @Test
    void neverActivatesReplacementIndexWhenValidationFails() {
        UUID versionId = UUID.randomUUID();
        IndexVersion building = new IndexVersion(
            versionId, 2, "echoarchive-search-v2", normalizer.version(), chunker.version(),
            "feature-hash-local", "unicode-ngram-hash", "1.0.0", 384,
            IndexVersionStatus.BUILDING, 0, 0, Map.of(), null, Instant.now(), null, null, null
        );
        when(jobRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(indexRepository.nextVersionNumber()).thenReturn(2);
        when(indexRepository.createIndexVersion(any())).thenReturn(building);
        when(jobRepository.save(any())).thenAnswer(inv -> {
            IndexingJob j = inv.getArgument(0);
            return new IndexingJob(
                UUID.randomUUID(), j.idempotencyKey(), j.indexVersionId(), j.jobType(),
                j.sourceType(), j.sourceId(), j.organizationId(), j.status(), j.attemptCount(),
                j.maxAttempts(), j.nextRetryAt(), j.totalDocuments(), j.processedDocuments(),
                j.skippedDocuments(), j.failedDocuments(), j.errorMessage(), j.requestedBy(),
                j.startedAt(), j.completedAt(), j.createdAt(), j.updatedAt()
            );
        });
        when(jobRepository.update(any())).thenAnswer(inv -> inv.getArgument(0));
        when(adapter.extractAllCandidates(any(), any())).thenReturn(List.of());
        when(indexRepository.countDocumentsByVersion(versionId)).thenReturn(1L);
        when(indexRepository.countChunksByVersion(versionId)).thenReturn(2L);
        // Simulate missing embeddings -> validation failure!
        when(indexRepository.countChunksMissingEmbedding(versionId)).thenReturn(1L);
        when(indexRepository.countMismatchedDimensionEmbeddings(versionId, 384)).thenReturn(0L);

        IndexingJob job = orchestrator.triggerFullReindex(null, null, true, false, "build-v2", UUID.randomUUID());

        assertEquals(IndexingJobStatus.RETRY_WAIT, job.status());
        verify(indexRepository).updateIndexVersionStatus(eq(versionId), eq(IndexVersionStatus.FAILED), eq(1L), eq(2L), any());
        verify(indexRepository, never()).activateIndexVersionAtomically(any());
    }

    @Test
    void skipsReEmbeddingWhenSourceContentHashIsUnchanged() {
        UUID versionId = UUID.randomUUID();
        UUID docId = UUID.randomUUID();
        UUID sourceId = UUID.randomUUID();
        String raw = "Pandvani performance documentation.";
        String title = "Pandvani";
        String normTitle = normalizer.normalize(title);
        String normContent = normalizer.normalize(raw);
        String expectedHash = normalizer.sha256(normTitle + "\n" + normContent + "\nhne");

        KnowledgeDocument doc = new KnowledgeDocument(
            docId, versionId, KnowledgeSourceType.ARCHIVE_DESCRIPTION, sourceId, 1,
            sourceId, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "hne",
            title, normTitle, raw, normContent, expectedHash, normalizer.version(),
            "PUBLIC", "PUBLISHED", KnowledgeDocument.EligibilityStatus.ELIGIBLE,
            ProvenanceSummary.empty(), Map.of(), Instant.now(), Instant.now()
        );

        IndexVersion active = new IndexVersion(
            versionId, 1, "idx-v1", normalizer.version(), chunker.version(),
            "feature-hash-local", "unicode-ngram-hash", "1.0.0", 384,
            IndexVersionStatus.ACTIVE, 1, 1, Map.of(), null, Instant.now(), Instant.now(), Instant.now(), null
        );

        when(indexRepository.findActiveIndexVersion()).thenReturn(Optional.of(active));
        when(jobRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(jobRepository.save(any())).thenAnswer(inv -> {
            IndexingJob j = inv.getArgument(0);
            return new IndexingJob(
                UUID.randomUUID(), j.idempotencyKey(), j.indexVersionId(), j.jobType(),
                j.sourceType(), j.sourceId(), j.organizationId(), j.status(), j.attemptCount(),
                j.maxAttempts(), j.nextRetryAt(), j.totalDocuments(), j.processedDocuments(),
                j.skippedDocuments(), j.failedDocuments(), j.errorMessage(), j.requestedBy(),
                j.startedAt(), j.completedAt(), j.createdAt(), j.updatedAt()
            );
        });
        when(jobRepository.update(any())).thenAnswer(inv -> inv.getArgument(0));
        when(adapter.extractById(sourceId, versionId)).thenReturn(Optional.of(doc));
        when(indexRepository.findKnowledgeDocument(versionId, KnowledgeSourceType.ARCHIVE_DESCRIPTION, sourceId))
            .thenReturn(Optional.of(doc));

        IndexingJob job = orchestrator.triggerIncrementalSourceReindex(
            KnowledgeSourceType.ARCHIVE_DESCRIPTION, sourceId, doc.organizationId(), "inc-1", UUID.randomUUID()
        );

        assertEquals(IndexingJobStatus.COMPLETED, job.status());
        assertEquals(0, job.processedDocuments());
        assertEquals(1, job.skippedDocuments());
        verify(indexRepository, never()).replaceChunksAndEmbeddings(any(), any(), any());
    }
}
