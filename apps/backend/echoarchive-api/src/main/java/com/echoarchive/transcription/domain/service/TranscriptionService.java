package com.echoarchive.transcription.domain.service;

import com.echoarchive.collection.domain.repository.AccessControlRepository;
import com.echoarchive.language.domain.model.Language;
import com.echoarchive.language.domain.repository.LanguageRepository;
import com.echoarchive.transcription.domain.exception.TranscriptionNotFoundException;
import com.echoarchive.transcription.domain.model.Transcription;
import com.echoarchive.transcription.domain.repository.TranscriptionRepository;
import com.echoarchive.transcription.domain.repository.TranscriptionSegmentRepository;
import com.echoarchive.transcription.domain.repository.TranscriptionReviewRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service for transcription management
 */
@Service
@Transactional
public class TranscriptionService {
    
    private final TranscriptionRepository transcriptionRepository;
    private final TranscriptionSegmentRepository segmentRepository;
    private final TranscriptionReviewRepository reviewRepository;
    private final LanguageRepository languageRepository;
    private final AccessControlRepository accessControlRepository;
    
    public TranscriptionService(
        TranscriptionRepository transcriptionRepository,
        TranscriptionSegmentRepository segmentRepository,
        TranscriptionReviewRepository reviewRepository,
        LanguageRepository languageRepository,
        AccessControlRepository accessControlRepository
    ) {
        this.transcriptionRepository = transcriptionRepository;
        this.segmentRepository = segmentRepository;
        this.reviewRepository = reviewRepository;
        this.languageRepository = languageRepository;
        this.accessControlRepository = accessControlRepository;
    }
    
    public Transcription createTranscription(UUID userId, UUID archiveRecordId, UUID mediaAssetId, UUID languageId) {
        // Verify language exists
        Language language = languageRepository.findById(languageId)
            .orElseThrow(() -> new IllegalArgumentException("Language not found: " + languageId));
        
        // Check access to archive record
        if (!accessControlRepository.canUserViewCollection(userId, archiveRecordId)) {
            throw new AccessDeniedException("User does not have access to this archive record");
        }
        
        var transcription = Transcription.builder()
            .archiveRecordId(archiveRecordId)
            .mediaAssetId(mediaAssetId)
            .languageId(languageId)
            .status(Transcription.TranscriptionStatus.SOURCE_AVAILABLE)
            .version(1)
            .createdAt(Instant.now())
            .build();
        
        return transcriptionRepository.save(transcription);
    }
    
    public Transcription getTranscription(UUID id) {
        return transcriptionRepository.findById(id)
            .orElseThrow(() -> new TranscriptionNotFoundException(id));
    }
    
    public List<Transcription> getTranscriptionsByRecordId(UUID archiveRecordId) {
        return transcriptionRepository.findByArchiveRecordId(archiveRecordId);
    }
    
    public Transcription updateTranscription(UUID transcriptionId, UUID userId, String fullText) {
        var transcription = transcriptionRepository.findById(transcriptionId)
            .orElseThrow(() -> new TranscriptionNotFoundException(transcriptionId));
        
        // Check if user created this transcription or has edit permission
        if (!transcription.getCreatedBy().equals(userId) && 
            !accessControlRepository.canUserUpdateCollection(userId, transcription.getArchiveRecordId())) {
            throw new AccessDeniedException("User does not have permission to edit this transcription");
        }
        
        if (transcription.getStatus() != Transcription.TranscriptionStatus.DRAFT_READY) {
            throw new IllegalStateException("Transcription is not in DRAFT_READY status");
        }
        
        var updatedTranscription = Transcription.builder()
            .id(transcription.getId())
            .archiveRecordId(transcription.getArchiveRecordId())
            .mediaAssetId(transcription.getMediaAssetId())
            .languageId(transcription.getLanguageId())
            .dialectId(transcription.getDialectId())
            .status(Transcription.TranscriptionStatus.DRAFT_READY)
            .sourceType(Transcription.TranscriptionSourceType.HUMAN_CORRECTED)
            .provider(transcription.getProvider())
            .providerVersion(transcription.getProviderVersion())
            .version(transcription.getVersion() + 1)
            .parentVersionId(transcription.getId())
            .fullText(fullText)
            .createdBy(transcription.getCreatedBy())
            .createdAt(transcription.getCreatedAt())
            .updatedAt(Instant.now())
            .build();
        
        return transcriptionRepository.save(updatedTranscription);
    }
    
    public Transcription submitForReview(UUID transcriptionId, UUID userId) {
        var transcription = transcriptionRepository.findById(transcriptionId)
            .orElseThrow(() -> new TranscriptionNotFoundException(transcriptionId));
        
        if (!transcription.getCreatedBy().equals(userId)) {
            throw new AccessDeniedException("Only the creator can submit for review");
        }
        
        var updatedTranscription = Transcription.builder()
            .id(transcription.getId())
            .archiveRecordId(transcription.getArchiveRecordId())
            .mediaAssetId(transcription.getMediaAssetId())
            .languageId(transcription.getLanguageId())
            .dialectId(transcription.getDialectId())
            .status(Transcription.TranscriptionStatus.IN_REVIEW)
            .sourceType(transcription.getSourceType())
            .provider(transcription.getProvider())
            .providerVersion(transcription.getProviderVersion())
            .version(transcription.getVersion())
            .parentVersionId(transcription.getParentVersionId())
            .fullText(transcription.getFullText())
            .createdBy(transcription.getCreatedBy())
            .createdAt(transcription.getCreatedAt())
            .updatedAt(Instant.now())
            .build();
        
        return transcriptionRepository.save(updatedTranscription);
    }
    
    public Transcription approveTranscription(UUID transcriptionId, UUID userId) {
        var transcription = transcriptionRepository.findById(transcriptionId)
            .orElseThrow(() -> new TranscriptionNotFoundException(transcriptionId));
        
        if (!accessControlRepository.canUserArchiveCollection(userId, transcription.getArchiveRecordId())) {
            throw new AccessDeniedException("User does not have permission to approve this transcription");
        }
        
        var updatedTranscription = Transcription.builder()
            .id(transcription.getId())
            .archiveRecordId(transcription.getArchiveRecordId())
            .mediaAssetId(transcription.getMediaAssetId())
            .languageId(transcription.getLanguageId())
            .dialectId(transcription.getDialectId())
            .status(Transcription.TranscriptionStatus.APPROVED)
            .sourceType(transcription.getSourceType())
            .provider(transcription.getProvider())
            .providerVersion(transcription.getProviderVersion())
            .version(transcription.getVersion())
            .parentVersionId(transcription.getParentVersionId())
            .fullText(transcription.getFullText())
            .createdBy(transcription.getCreatedBy())
            .createdAt(transcription.getCreatedAt())
            .updatedAt(Instant.now())
            .build();
        
        var saved = transcriptionRepository.save(updatedTranscription);
        
        // Create review record
        reviewRepository.save(com.echoarchive.transcription.domain.model.TranscriptionReview.builder()
            .transcriptionId(transcriptionId)
            .reviewedById(userId)
            .status(com.echoarchive.transcription.domain.model.TranscriptionReview.TranscriptionReviewStatus.APPROVED)
            .reviewedAt(Instant.now())
            .previousVersionId(null)
            .build());
        
        return saved;
    }
    
    public List<Transcription> getApprovedTranscriptionsByRecordId(UUID archiveRecordId) {
        return transcriptionRepository.findApprovedByRecordId(archiveRecordId);
    }
    
    public void deleteTranscription(UUID transcriptionId, UUID userId) {
        var transcription = transcriptionRepository.findById(transcriptionId)
            .orElseThrow(() -> new TranscriptionNotFoundException(transcriptionId));
        
        if (!transcription.getCreatedBy().equals(userId)) {
            throw new AccessDeniedException("Only the creator can delete this transcription");
        }
        
        transcriptionRepository.delete(transcription);
    }
}
