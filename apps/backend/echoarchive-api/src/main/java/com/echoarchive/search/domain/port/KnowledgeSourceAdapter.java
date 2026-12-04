package com.echoarchive.search.domain.port;

import com.echoarchive.search.domain.model.KnowledgeDocument;
import com.echoarchive.search.domain.model.KnowledgeSourceType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter extracting source content and provenance metadata into canonical KnowledgeDocuments.
 */
public interface KnowledgeSourceAdapter {

    KnowledgeSourceType sourceType();

    Optional<KnowledgeDocument> extractById(UUID sourceId, UUID indexVersionId);

    List<KnowledgeDocument> extractByArchiveRecord(UUID archiveRecordId, UUID indexVersionId);

    List<KnowledgeDocument> extractAllCandidates(UUID organizationId, UUID indexVersionId);
}
