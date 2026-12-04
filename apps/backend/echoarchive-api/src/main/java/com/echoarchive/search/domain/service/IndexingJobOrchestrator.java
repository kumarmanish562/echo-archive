package com.echoarchive.search.domain.service;

import com.echoarchive.processing.domain.model.OutboxEvent;
import com.echoarchive.processing.domain.repository.OutboxRepository;
import com.echoarchive.search.domain.model.*;
import com.echoarchive.search.domain.port.EmbeddingProvider;
import com.echoarchive.search.domain.port.KnowledgeSourceAdapter;
import com.echoarchive.search.domain.port.SemanticChunker;
import com.echoarchive.search.domain.port.TextNormalizer;
import com.echoarchive.search.domain.repository.IndexingJobRepository;
import com.echoarchive.search.domain.repository.SearchIndexRepository;
import com.echoarchive.search.infrastructure.embedding.EmbeddingProviderRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

/**
 * Coordinates idempotent indexing jobs, retries, safe versioned index builds,
 * validation before activation, and incremental source/record re-indexing.
 */
@Service
public class IndexingJobOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(IndexingJobOrchestrator.class);

    private final List<KnowledgeSourceAdapter> sourceAdapters;
    private final KnowledgePipelineService pipelineService;
    private final SearchIndexRepository indexRepository;
    private final IndexingJobRepository jobRepository;
    private final EmbeddingProviderRegistry providerRegistry;
    private final TextNormalizer normalizer;
    private final SemanticChunker chunker;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public IndexingJobOrchestrator(
        List<KnowledgeSourceAdapter> sourceAdapters,
        KnowledgePipelineService pipelineService,
        SearchIndexRepository indexRepository,
        IndexingJobRepository jobRepository,
        EmbeddingProviderRegistry providerRegistry,
        TextNormalizer normalizer,
        SemanticChunker chunker,
        OutboxRepository outboxRepository,
        ObjectMapper objectMapper
    ) {
        this.sourceAdapters = sourceAdapters;
        this.pipelineService = pipelineService;
        this.indexRepository = indexRepository;
        this.jobRepository = jobRepository;
        this.providerRegistry = providerRegistry;
        this.normalizer = normalizer;
        this.chunker = chunker;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Builds a new isolated index version, validates integrity, and activates it atomically
     * ONLY after validation succeeds. The previous ACTIVE index remains untouched if validation fails.
     */
    public IndexingJob triggerFullReindex(
        UUID organizationId,
        String providerId,
        boolean autoActivate,
        boolean forceReembed,
        String idempotencyKey,
        UUID requestedBy
    ) {
        String resolvedKey = (idempotencyKey != null && !idempotencyKey.isBlank())
            ? idempotencyKey
            : "full-reindex:" + (organizationId != null ? organizationId : "all") + ":" + UUID.randomUUID();

        Optional<IndexingJob> existing = jobRepository.findByIdempotencyKey(resolvedKey);
        if (existing.isPresent()) {
            log.info("Returning existing indexing job {} for idempotencyKey {}", existing.get().id(), resolvedKey);
            return existing.get();
        }

        EmbeddingProvider provider = (providerId != null && !providerId.isBlank())
            ? providerRegistry.getProvider(providerId)
            : providerRegistry.getActiveProvider();

        int nextVer = indexRepository.nextVersionNumber();
        IndexVersion newVersion = indexRepository.createIndexVersion(new IndexVersion(
            null,
            nextVer,
            "echoarchive-search-v" + nextVer,
            normalizer.version(),
            chunker.version(),
            provider.providerId(),
            provider.modelName(),
            provider.modelVersion(),
            provider.dimension(),
            IndexVersionStatus.BUILDING,
            0L,
            0L,
            Map.of(),
            requestedBy,
            Instant.now(),
            null,
            null,
            null
        ));

        IndexingJob job = jobRepository.save(new IndexingJob(
            null,
            resolvedKey,
            newVersion.id(),
            IndexingJobType.FULL_REINDEX,
            null,
            null,
            organizationId,
            IndexingJobStatus.RUNNING,
            1,
            3,
            null,
            0,
            0,
            0,
            0,
            null,
            requestedBy,
            Instant.now(),
            null,
            Instant.now(),
            Instant.now()
        ));

        return executeFullBuild(job, newVersion, organizationId, autoActivate, forceReembed);
    }

    public IndexingJob triggerIncrementalSourceReindex(
        KnowledgeSourceType sourceType,
        UUID sourceId,
        UUID organizationId,
        String idempotencyKey,
        UUID requestedBy
    ) {
        String resolvedKey = (idempotencyKey != null && !idempotencyKey.isBlank())
            ? idempotencyKey
            : "inc:" + sourceType + ":" + sourceId + ":" + Instant.now().toEpochMilli();

        Optional<IndexingJob> existing = jobRepository.findByIdempotencyKey(resolvedKey);
        if (existing.isPresent()) {
            return existing.get();
        }

        IndexVersion active = indexRepository.findActiveIndexVersion()
            .orElse(null);

        if (active == null) {
            return triggerFullReindex(organizationId, null, true, false, resolvedKey, requestedBy);
        }

        IndexingJob job = jobRepository.save(new IndexingJob(
            null,
            resolvedKey,
            active.id(),
            IndexingJobType.INCREMENTAL_SOURCE,
            sourceType,
            sourceId,
            organizationId,
            IndexingJobStatus.RUNNING,
            1,
            3,
            null,
            0,
            0,
            0,
            0,
            null,
            requestedBy,
            Instant.now(),
            null,
            Instant.now(),
            Instant.now()
        ));

        return executeIncremental(job, active, sourceType, sourceId);
    }

    public IndexVersion activateValidatedVersion(UUID versionId) {
        indexRepository.activateIndexVersionAtomically(versionId);
        IndexVersion activated = indexRepository.findIndexVersionById(versionId).orElseThrow();
        publishOutboxEvent("SEARCH_INDEX_ACTIVATED", versionId.toString(), Map.of(
            "indexVersionId", activated.id().toString(),
            "versionNumber", activated.versionNumber(),
            "embeddingModel", activated.embeddingModel()
        ));
        return activated;
    }

    @Scheduled(fixedDelay = 30000)
    public void processRetryableJobs() {
        List<IndexingJob> retryable = jobRepository.findRetryableJobs(Instant.now());
        for (IndexingJob job : retryable) {
            try {
                if (job.jobType() == IndexingJobType.INCREMENTAL_SOURCE && job.sourceType() != null && job.sourceId() != null) {
                    IndexVersion active = indexRepository.findIndexVersionById(job.indexVersionId())
                        .or(() -> indexRepository.findActiveIndexVersion())
                        .orElse(null);
                    if (active != null) {
                        executeIncremental(job, active, job.sourceType(), job.sourceId());
                    }
                } else if (job.indexVersionId() != null) {
                    IndexVersion version = indexRepository.findIndexVersionById(job.indexVersionId()).orElse(null);
                    if (version != null) {
                        executeFullBuild(job, version, job.organizationId(), true, false);
                    }
                }
            } catch (Exception ex) {
                log.error("Retry failed for indexing job {}", job.id(), ex);
            }
        }
    }

    private IndexingJob executeFullBuild(
        IndexingJob job,
        IndexVersion targetVersion,
        UUID organizationId,
        boolean autoActivate,
        boolean forceReembed
    ) {
        int total = 0;
        int processed = 0;
        int skipped = 0;
        int failed = 0;
        String lastError = null;

        try {
            List<KnowledgeDocument> allDocs = new ArrayList<>();
            for (KnowledgeSourceAdapter adapter : sourceAdapters) {
                allDocs.addAll(adapter.extractAllCandidates(organizationId, targetVersion.id()));
            }
            total = allDocs.size();
            for (KnowledgeDocument doc : allDocs) {
                try {
                    var outcome = pipelineService.processDocument(doc, targetVersion, forceReembed);
                    if (outcome == KnowledgePipelineService.PipelineOutcome.INDEXED) processed++;
                    else skipped++;
                } catch (Exception docEx) {
                    failed++;
                    lastError = docEx.getMessage();
                    log.error("Failed indexing {}:{} into version {}", doc.sourceType(), doc.sourceId(), targetVersion.versionNumber(), docEx);
                }
            }

            long docCount = indexRepository.countDocumentsByVersion(targetVersion.id());
            long chunkCount = indexRepository.countChunksByVersion(targetVersion.id());
            long missingEmbeddings = indexRepository.countChunksMissingEmbedding(targetVersion.id());
            long dimMismatches = indexRepository.countMismatchedDimensionEmbeddings(targetVersion.id(), targetVersion.embeddingDimension());

            boolean valid = failed == 0 && missingEmbeddings == 0 && dimMismatches == 0;
            Map<String, Object> report = Map.of(
                "documentCount", docCount,
                "chunkCount", chunkCount,
                "missingEmbeddings", missingEmbeddings,
                "dimensionMismatches", dimMismatches,
                "failedDocuments", failed,
                "valid", valid
            );
            String reportJson = objectMapper.writeValueAsString(report);

            if (!valid) {
                indexRepository.updateIndexVersionStatus(targetVersion.id(), IndexVersionStatus.FAILED, docCount, chunkCount, reportJson);
                return markFailedOrRetry(job, total, processed, skipped, failed,
                    lastError != null ? lastError : "Index validation failed: missingEmbeddings=" + missingEmbeddings + ", dimMismatches=" + dimMismatches);
            }

            indexRepository.updateIndexVersionStatus(targetVersion.id(), IndexVersionStatus.VALIDATED, docCount, chunkCount, reportJson);
            if (autoActivate) {
                indexRepository.activateIndexVersionAtomically(targetVersion.id());
            }

            IndexingJob completed = jobRepository.update(new IndexingJob(
                job.id(), job.idempotencyKey(), targetVersion.id(), job.jobType(), job.sourceType(), job.sourceId(),
                job.organizationId(), IndexingJobStatus.COMPLETED, job.attemptCount(), job.maxAttempts(), null,
                total, processed, skipped, failed, null, job.requestedBy(), job.startedAt(), Instant.now(), job.createdAt(), Instant.now()
            ));
            publishOutboxEvent("SEARCH_REINDEX_COMPLETED", targetVersion.id().toString(), report);
            return completed;
        } catch (Exception ex) {
            indexRepository.updateIndexVersionStatus(targetVersion.id(), IndexVersionStatus.FAILED, 0L, 0L, "{}");
            return markFailedOrRetry(job, total, processed, skipped, failed + 1, ex.getMessage());
        }
    }

    private IndexingJob executeIncremental(IndexingJob job, IndexVersion active, KnowledgeSourceType sourceType, UUID sourceId) {
        try {
            KnowledgeSourceAdapter adapter = sourceAdapters.stream()
                .filter(a -> a.sourceType() == sourceType)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No KnowledgeSourceAdapter for " + sourceType));

            Optional<KnowledgeDocument> docOpt = adapter.extractById(sourceId, active.id());
            int processed = 0;
            int skipped = 0;
            if (docOpt.isEmpty()) {
                indexRepository.deleteDocumentFromIndex(active.id(), sourceType, sourceId);
                skipped = 1;
            } else {
                var outcome = pipelineService.processDocument(docOpt.get(), active, false);
                if (outcome == KnowledgePipelineService.PipelineOutcome.INDEXED) processed = 1;
                else skipped = 1;
            }
            long docCount = indexRepository.countDocumentsByVersion(active.id());
            long chunkCount = indexRepository.countChunksByVersion(active.id());
            indexRepository.updateIndexVersionStatus(active.id(), active.status(), docCount, chunkCount, null);

            return jobRepository.update(new IndexingJob(
                job.id(), job.idempotencyKey(), active.id(), job.jobType(), sourceType, sourceId,
                job.organizationId(), IndexingJobStatus.COMPLETED, job.attemptCount(), job.maxAttempts(), null,
                1, processed, skipped, 0, null, job.requestedBy(), job.startedAt(), Instant.now(), job.createdAt(), Instant.now()
            ));
        } catch (Exception ex) {
            return markFailedOrRetry(job, 1, 0, 0, 1, ex.getMessage());
        }
    }

    private IndexingJob markFailedOrRetry(IndexingJob job, int total, int processed, int skipped, int failed, String errorMessage) {
        boolean canRetry = job.attemptCount() < job.maxAttempts();
        IndexingJobStatus nextStatus = canRetry ? IndexingJobStatus.RETRY_WAIT : IndexingJobStatus.FAILED;
        Instant nextRetry = canRetry ? Instant.now().plusSeconds(30L * job.attemptCount()) : null;
        return jobRepository.update(new IndexingJob(
            job.id(), job.idempotencyKey(), job.indexVersionId(), job.jobType(), job.sourceType(), job.sourceId(),
            job.organizationId(), nextStatus, job.attemptCount() + (canRetry ? 1 : 0), job.maxAttempts(), nextRetry,
            total, processed, skipped, failed, errorMessage, job.requestedBy(), job.startedAt(),
            canRetry ? null : Instant.now(), job.createdAt(), Instant.now()
        ));
    }

    private void publishOutboxEvent(String eventType, String routingKey, Map<String, Object> payloadMap) {
        try {
            String json = objectMapper.writeValueAsString(payloadMap);
            outboxRepository.save(OutboxEvent.builder()
                .id(UUID.randomUUID())
                .eventType(eventType)
                .routingKey(routingKey)
                .payload(json)
                .createdAt(Instant.now())
                .published(false)
                .build());
        } catch (Exception e) {
            log.warn("Could not write search outbox event {}: {}", eventType, e.getMessage());
        }
    }
}
