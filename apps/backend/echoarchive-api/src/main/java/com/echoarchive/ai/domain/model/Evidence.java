package com.echoarchive.ai.domain.model;

import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.model.ProvenanceSummary;
import com.echoarchive.search.domain.model.SourceReference;

import java.util.UUID;

/**
 * Validated, permission-filtered evidence unit supplied to context assembly and claim validation.
 */
public record Evidence(
    String evidenceId,
    UUID snapshotId,
    UUID knowledgeDocumentId,
    UUID recordId,
    UUID chunkId,
    UUID organizationId,
    UUID collectionId,
    KnowledgeSourceType sourceType,
    UUID sourceId,
    int sourceVersion,
    String languageCode,
    String title,
    String excerpt,
    SourceReference sourceReference,
    String provenanceStatus,
    String sourceStatus,
    double retrievalScore,
    int retrievalRank,
    String evidenceHash,
    boolean translatedSource,
    ProvenanceSummary provenanceSummary
) {}
