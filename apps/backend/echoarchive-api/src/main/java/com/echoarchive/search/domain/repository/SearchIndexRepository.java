package com.echoarchive.search.domain.repository;

import com.echoarchive.search.domain.model.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SearchIndexRepository {

    IndexVersion createIndexVersion(IndexVersion version);

    Optional<IndexVersion> findIndexVersionById(UUID id);

    Optional<IndexVersion> findActiveIndexVersion();

    List<IndexVersion> findAllIndexVersions();

    int nextVersionNumber();

    void updateIndexVersionStatus(UUID id, IndexVersionStatus status, long docCount, long chunkCount, String validationReportJson);

    void activateIndexVersionAtomically(UUID targetVersionId);

    KnowledgeDocument upsertKnowledgeDocument(KnowledgeDocument document);

    Optional<KnowledgeDocument> findKnowledgeDocument(UUID indexVersionId, KnowledgeSourceType sourceType, UUID sourceId);

    void replaceChunksAndEmbeddings(UUID documentId, List<KnowledgeChunk> chunks, List<ChunkEmbedding> embeddings);

    void deleteDocumentFromIndex(UUID indexVersionId, KnowledgeSourceType sourceType, UUID sourceId);

    long countDocumentsByVersion(UUID indexVersionId);

    long countChunksByVersion(UUID indexVersionId);

    long countChunksMissingEmbedding(UUID indexVersionId);

    long countMismatchedDimensionEmbeddings(UUID indexVersionId, int expectedDimension);
}
