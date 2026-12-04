package com.echoarchive.translation.domain.service;

import com.echoarchive.collection.domain.repository.AccessControlRepository;
import com.echoarchive.language.domain.model.Language;
import com.echoarchive.language.domain.repository.LanguageRepository;
import com.echoarchive.transcription.domain.repository.TranscriptionRepository;
import com.echoarchive.translation.domain.exception.TranslationNotFoundException;
import com.echoarchive.translation.domain.model.Translation;
import com.echoarchive.translation.domain.repository.TranslationRepository;
import com.echoarchive.translation.domain.repository.TranslationReviewRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service for translation management
 */
@Service
@Transactional
public class TranslationService {
    
    private final TranslationRepository translationRepository;
    private final TranslationReviewRepository reviewRepository;
    private final TranscriptionRepository transcriptionRepository;
    private final LanguageRepository languageRepository;
    private final AccessControlRepository accessControlRepository;
    
    public TranslationService(
        TranslationRepository translationRepository,
        TranslationReviewRepository reviewRepository,
        TranscriptionRepository transcriptionRepository,
        LanguageRepository languageRepository,
        AccessControlRepository accessControlRepository
    ) {
        this.translationRepository = translationRepository;
        this.reviewRepository = reviewRepository;
        this.transcriptionRepository = transcriptionRepository;
        this.languageRepository = languageRepository;
        this.accessControlRepository = accessControlRepository;
    }
    
    public Translation createTranslation(
        UUID userId,
        UUID sourceTranscriptionId,
        UUID targetLanguageId
    ) {
        // Verify target language exists
        Language targetLanguage = languageRepository.findById(targetLanguageId)
            .orElseThrow(() -> new IllegalArgumentException("Target language not found: " + targetLanguageId));
        
        // Get source transcription
        var sourceTranscription = transcriptionRepository.findById(sourceTranscriptionId)
            .orElseThrow(() -> new IllegalArgumentException("Source transcription not found: " + sourceTranscriptionId));
        
        // Check access
        if (!accessControlRepository.canUserViewCollection(userId, sourceTranscription.getArchiveRecordId())) {
            throw new AccessDeniedException("User does not have access to this record");
        }
        
        var translation = Translation.builder()
            .sourceTranscriptionId(sourceTranscriptionId)
            .sourceLanguageId(sourceTranscription.getLanguageId())
            .targetLanguageId(targetLanguageId)
            .translationMethod(Translation.TranslationMethod.HUMAN_TRANSLATION)
            .provider("manual")
            .providerVersion("1.0.0")
            .version(1)
            .createdAt(Instant.now())
            .build();
        
        return translationRepository.save(translation);
    }
    
    public Translation getTranslation(UUID id) {
        return translationRepository.findById(id)
            .orElseThrow(() -> new TranslationNotFoundException(id));
    }
    
    public List<Translation> getTranslationsByTranscriptionId(UUID transcriptionId) {
        return translationRepository.findBySourceTranscriptionId(transcriptionId);
    }
    
    public Translation updateTranslation(UUID translationId, UUID userId, String translatedText) {
        var translation = translationRepository.findById(translationId)
            .orElseThrow(() -> new TranslationNotFoundException(translationId));
        
        // Check if user created this translation or has edit permission
        if (!translation.getCreatedBy().equals(userId) && 
            !accessControlRepository.canUserUpdateCollection(userId, getRecordIdForTranslation(translation))) {
            throw new AccessDeniedException("User does not have permission to edit this translation");
        }
        
        var updatedTranslation = Translation.builder()
            .id(translation.getId())
            .sourceTranscriptionId(translation.getSourceTranscriptionId())
            .sourceTranslationId(translation.getSourceTranslationId())
            .sourceLanguageId(translation.getSourceLanguageId())
            .targetLanguageId(translation.getTargetLanguageId())
            .translatedText(translatedText)
            .translationMethod(translation.getTranslationMethod())
            .provider(translation.getProvider())
            .providerVersion(translation.getProviderVersion())
            .version(translation.getVersion() + 1)
            .status(Translation.TranslationStatus.TRANSLATION_DRAFT)
            .createdBy(translation.getCreatedBy())
            .createdAt(translation.getCreatedAt())
            .reviewedAt(translation.getReviewedAt())
            .build();
        
        return translationRepository.save(updatedTranslation);
    }
    
    public Translation submitTranslationForReview(UUID translationId, UUID userId) {
        var translation = translationRepository.findById(translationId)
            .orElseThrow(() -> new TranslationNotFoundException(translationId));
        
        if (!translation.getCreatedBy().equals(userId)) {
            throw new AccessDeniedException("Only the creator can submit for review");
        }
        
        var updatedTranslation = Translation.builder()
            .id(translation.getId())
            .sourceTranscriptionId(translation.getSourceTranscriptionId())
            .sourceTranslationId(translation.getSourceTranslationId())
            .sourceLanguageId(translation.getSourceLanguageId())
            .targetLanguageId(translation.getTargetLanguageId())
            .translatedText(translation.getTranslatedText())
            .translationMethod(translation.getTranslationMethod())
            .provider(translation.getProvider())
            .providerVersion(translation.getProviderVersion())
            .version(translation.getVersion())
            .status(Translation.TranslationStatus.IN_REVIEW)
            .createdBy(translation.getCreatedBy())
            .createdAt(translation.getCreatedAt())
            .reviewedAt(translation.getReviewedAt())
            .build();
        
        return translationRepository.save(updatedTranslation);
    }
    
    public Translation approveTranslation(UUID translationId, UUID userId) {
        var translation = translationRepository.findById(translationId)
            .orElseThrow(() -> new TranslationNotFoundException(translationId));
        
        if (!accessControlRepository.canUserArchiveCollection(userId, getRecordIdForTranslation(translation))) {
            throw new AccessDeniedException("User does not have permission to approve this translation");
        }
        
        var updatedTranslation = Translation.builder()
            .id(translation.getId())
            .sourceTranscriptionId(translation.getSourceTranscriptionId())
            .sourceTranslationId(translation.getSourceTranslationId())
            .sourceLanguageId(translation.getSourceLanguageId())
            .targetLanguageId(translation.getTargetLanguageId())
            .translatedText(translation.getTranslatedText())
            .translationMethod(translation.getTranslationMethod())
            .provider(translation.getProvider())
            .providerVersion(translation.getProviderVersion())
            .version(translation.getVersion())
            .status(Translation.TranslationStatus.APPROVED)
            .createdBy(translation.getCreatedBy())
            .createdAt(translation.getCreatedAt())
            .reviewedAt(Instant.now())
            .reviewedBy(userId)
            .build();
        
        var saved = translationRepository.save(updatedTranslation);
        
        // Create review record
        reviewRepository.save(com.echoarchive.translation.domain.model.TranslationReview.builder()
            .translationId(translationId)
            .reviewedById(userId)
            .status(com.echoarchive.translation.domain.model.TranslationReview.TranslationReviewStatus.APPROVED)
            .reviewedAt(Instant.now())
            .build());
        
        return saved;
    }
    
    public Translation rejectTranslation(UUID translationId, UUID userId, String comment) {
        var translation = translationRepository.findById(translationId)
            .orElseThrow(() -> new TranslationNotFoundException(translationId));
        
        if (!accessControlRepository.canUserArchiveCollection(userId, getRecordIdForTranslation(translation))) {
            throw new AccessDeniedException("User does not have permission to reject this translation");
        }
        
        var updatedTranslation = Translation.builder()
            .id(translation.getId())
            .sourceTranscriptionId(translation.getSourceTranscriptionId())
            .sourceTranslationId(translation.getSourceTranslationId())
            .sourceLanguageId(translation.getSourceLanguageId())
            .targetLanguageId(translation.getTargetLanguageId())
            .translatedText(translation.getTranslatedText())
            .translationMethod(translation.getTranslationMethod())
            .provider(translation.getProvider())
            .providerVersion(translation.getProviderVersion())
            .version(translation.getVersion())
            .status(Translation.TranslationStatus.REJECTED)
            .createdBy(translation.getCreatedBy())
            .createdAt(translation.getCreatedAt())
            .reviewedAt(Instant.now())
            .reviewedBy(userId)
            .build();
        
        var saved = translationRepository.save(updatedTranslation);
        
        // Create review record
        reviewRepository.save(com.echoarchive.translation.domain.model.TranslationReview.builder()
            .translationId(translationId)
            .reviewedById(userId)
            .status(com.echoarchive.translation.domain.model.TranslationReview.TranslationReviewStatus.REJECTED)
            .comment(comment)
            .reviewedAt(Instant.now())
            .build());
        
        return saved;
    }
    
    public Translation getLatestApprovedTranslation(UUID sourceTranscriptionId, UUID targetLanguageId) {
        return translationRepository.findLatestApproved(sourceTranscriptionId, targetLanguageId)
            .orElse(null);
    }
    
    private UUID getRecordIdForTranslation(Translation translation) {
        // Get the source transcription's archive record ID
        return UUID.randomUUID(); // TODO: Implement when we have transcription service
    }
}
