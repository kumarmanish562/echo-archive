package com.echoarchive.transcription.domain.repository;

import com.echoarchive.transcription.domain.model.TranscriptionSegment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for transcription segments
 */
public interface TranscriptionSegmentRepository {
    
    Optional<TranscriptionSegment> findById(UUID id);
    
    List<TranscriptionSegment> findByTranscriptionId(UUID transcriptionId);
    
    List<TranscriptionSegment> findByTranscriptionIdOrderBySequenceNumber(UUID transcriptionId);
    
    Optional<TranscriptionSegment> findByTranscriptionIdAndSequenceNumber(UUID transcriptionId, Integer sequenceNumber);
    
    TranscriptionSegment save(TranscriptionSegment segment);
    
    void delete(TranscriptionSegment segment);
}
