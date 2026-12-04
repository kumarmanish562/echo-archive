package com.echoarchive.search.domain.service;

import com.echoarchive.search.domain.model.*;
import com.echoarchive.search.domain.port.EmbeddingProvider;
import com.echoarchive.search.domain.port.SemanticChunker;
import com.echoarchive.search.domain.port.TextNormalizer;
import com.echoarchive.search.domain.repository.SearchIndexRepository;
import com.echoarchive.search.domain.repository.SearchSourcePolicyRepository;
import com.echoarchive.search.infrastructure.embedding.EmbeddingProviderRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

/**
 * Executes the end-to-end knowledge document pipeline:
 * eligibility check -> normalization -> source-aware chunking -> batched embedding -> pgvector persistence.
 */
@Service
public class KnowledgePipelineService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgePipelineService.class);

    private final IndexingEligibilityService eligibilityService;
    private final TextNormalizer normalizer;
    private final SemanticChunker chunker;
    private final EmbeddingProviderRegistry providerRegistry;
    private final SearchIndexRepository indexRepository;
    private final SearchSourcePolicyRepository policyRepository;

    public KnowledgePipelineService(
        IndexingEligibilityService eligibilityService,
        TextNormalizer normalizer,
        SemanticChunker chunker,
        EmbeddingProviderRegistry providerRegistry,
        SearchIndexRepository indexRepository,
        SearchSourcePolicyRepository policyRepository
    ) {
        this.eligibilityService = eligibilityService;
        this.normalizer = normalizer;
        this.chunker = chunker;
        this.providerRegistry = providerRegistry;
        this.indexRepository = indexRepository;
        this.policyRepository = policyRepository;
    }

    @Transactional
    public PipelineOutcome processDocument(KnowledgeDocument candidate, IndexVersion targetVersion, boolean forceReembed) {
        SearchSourcePolicy policy = policyRepository
            .findBySource(candidate.sourceType(), candidate.sourceId())
            .orElse(null);

        KnowledgeDocument.EligibilityStatus eligibility = eligibilityService.evaluate(candidate, policy);
        if (eligibility != KnowledgeDocument.EligibilityStatus.ELIGIBLE) {
            indexRepository.deleteDocumentFromIndex(targetVersion.id(), candidate.sourceType(), candidate.sourceId());
            log.debug("Excluded {}:{} from index {} due to {}", candidate.sourceType(), candidate.sourceId(), targetVersion.versionNumber(), eligibility);
            return PipelineOutcome.EXCLUDED;
        }

        String normalizedTitle = normalizer.normalize(candidate.title());
        String normalizedContent = normalizer.normalize(candidate.rawContent());
        String contentHash = normalizer.sha256(normalizedTitle + "\n" + normalizedContent + "\n" + candidate.languageCode());

        Optional<KnowledgeDocument> existingOpt = indexRepository.findKnowledgeDocument(
            targetVersion.id(), candidate.sourceType(), candidate.sourceId()
        );
        if (!forceReembed && existingOpt.isPresent()) {
            KnowledgeDocument existing = existingOpt.get();
            if (Objects.equals(existing.contentHash(), contentHash)
                && Objects.equals(existing.normalizerVersion(), normalizer.version())
                && existing.eligibilityStatus() == KnowledgeDocument.EligibilityStatus.ELIGIBLE) {
                return PipelineOutcome.SKIPPED_UNCHANGED;
            }
        }

        EmbeddingProvider provider = providerRegistry.requireCompatibleForIndex(targetVersion);
        if (!provider.supportsLanguage(candidate.languageCode())) {
            log.warn("Skipping {}:{} because active embedding model {} does not support language {}",
                candidate.sourceType(), candidate.sourceId(), provider.modelName(), candidate.languageCode());
            return PipelineOutcome.EXCLUDED;
        }

        KnowledgeDocument normalizedDoc = new KnowledgeDocument(
            existingOpt.map(KnowledgeDocument::id).orElse(null),
            targetVersion.id(),
            candidate.sourceType(),
            candidate.sourceId(),
            candidate.sourceVersion(),
            candidate.archiveRecordId(),
            candidate.collectionId(),
            candidate.organizationId(),
            candidate.categoryId(),
            candidate.languageCode(),
            candidate.title(),
            normalizedTitle,
            candidate.rawContent(),
            normalizedContent,
            contentHash,
            normalizer.version(),
            candidate.visibility(),
            candidate.sourceStatus(),
            KnowledgeDocument.EligibilityStatus.ELIGIBLE,
            candidate.provenanceSummary(),
            candidate.metadata(),
            candidate.createdAt(),
            Instant.now()
        );

        KnowledgeDocument persistedDoc = indexRepository.upsertKnowledgeDocument(normalizedDoc);
        List<KnowledgeChunk> rawChunks = chunker.chunk(persistedDoc);
        if (rawChunks.isEmpty()) {
            indexRepository.replaceChunksAndEmbeddings(persistedDoc.id(), List.of(), List.of());
            return PipelineOutcome.EXCLUDED;
        }

        List<KnowledgeChunk> chunks = rawChunks.stream()
            .map(c -> new KnowledgeChunk(
                c.id(),
                targetVersion.id(),
                persistedDoc.id(),
                c.sourceType(),
                c.sourceId(),
                c.sourceVersion(),
                c.archiveRecordId(),
                c.collectionId(),
                c.organizationId(),
                c.categoryId(),
                c.languageCode(),
                c.chunkIndex(),
                c.chunkType(),
                c.title(),
                c.originalExcerpt(),
                c.normalizedText(),
                c.chunkHash(),
                c.tokenEstimate(),
                c.pageNumber(),
                c.startTimeMs(),
                c.endTimeMs(),
                c.segmentId(),
                c.paragraphIndex(),
                c.speakerLabel(),
                c.claimId(),
                c.termId(),
                c.provenanceSummary(),
                c.metadata(),
                c.createdAt()
            ))
            .toList();

        List<EmbeddingProvider.EmbeddingInput> inputs = chunks.stream()
            .map(c -> new EmbeddingProvider.EmbeddingInput(c.normalizedText(), c.languageCode()))
            .toList();
        List<float[]> vectors = provider.embedBatch(inputs);
        if (vectors.size() != chunks.size()) {
            throw new IllegalStateException("Embedding count mismatch: expected " + chunks.size() + ", got " + vectors.size());
        }

        List<ChunkEmbedding> embeddings = new ArrayList<>(chunks.size());
        for (int i = 0; i < chunks.size(); i++) {
            float[] vec = vectors.get(i);
            if (vec.length != targetVersion.embeddingDimension()) {
                throw new IllegalArgumentException(
                    "Embedding vector dimension " + vec.length + " does not match index dimension " + targetVersion.embeddingDimension()
                );
            }
            embeddings.add(new ChunkEmbedding(
                UUID.randomUUID(),
                chunks.get(i).id(),
                targetVersion.id(),
                provider.providerId(),
                provider.modelName(),
                provider.modelVersion(),
                provider.dimension(),
                vec,
                Map.of(
                    "normalizerVersion", normalizer.version(),
                    "chunkerVersion", chunker.version(),
                    "languageCode", chunks.get(i).languageCode()
                ),
                Instant.now()
            ));
        }

        indexRepository.replaceChunksAndEmbeddings(persistedDoc.id(), chunks, embeddings);
        return PipelineOutcome.INDEXED;
    }

    public enum PipelineOutcome {
        INDEXED,
        SKIPPED_UNCHANGED,
        EXCLUDED
    }
}
