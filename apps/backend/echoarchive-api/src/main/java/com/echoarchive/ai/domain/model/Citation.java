package com.echoarchive.ai.domain.model;

import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.model.SourceReference;

import java.util.UUID;

public record Citation(
    UUID id,
    String citationKey,
    String evidenceId,
    UUID evidenceSnapshotId,
    UUID recordId,
    UUID chunkId,
    KnowledgeSourceType sourceType,
    UUID sourceId,
    int sourceVersion,
    String title,
    String languageCode,
    SourceReference sourceReference,
    boolean translatedSource
) {}
