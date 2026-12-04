package com.echoarchive.search.domain.port;

import com.echoarchive.search.domain.model.KnowledgeChunk;
import com.echoarchive.search.domain.model.KnowledgeDocument;

import java.util.List;

/**
 * Source-aware semantic chunker that respects structural boundaries
 * (paragraphs, PDF pages, audio/video timestamps, segments, terminology entries, verification claims).
 */
public interface SemanticChunker {

    String version();

    List<KnowledgeChunk> chunk(KnowledgeDocument document);
}
