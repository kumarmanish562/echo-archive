package com.echoarchive.transcription.domain.repository;

import com.echoarchive.transcription.domain.model.TranscriptionReview;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for transcription reviews
 */
public interface TranscriptionReviewRepository {
    
    Optional<TranscriptionReview> findById(UUID id);
    
    List<TranscriptionReview> findByTranscriptionId(UUID transcriptionId);
    
    List<TranscriptionReview> findByReviewedById(UUID reviewedById);
    
    TranscriptionReview save(TranscriptionReview review);
    
    void delete(TranscriptionReview review);
}
