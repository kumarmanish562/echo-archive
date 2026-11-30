package com.echoarchive.language.domain.adapter;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Interface for transcription providers
 */
public interface TranscriptionProvider {
    
    /**
     * Check if provider supports the given language and media type
     */
    boolean supports(
        String languageCode,
        String mediaType
    );
    
    /**
     * Transcribe audio/video media
     */
    TranscriptionResult transcribe(
        TranscriptionRequest request
    );
    
    /**
     * Get provider name
     */
    String getProviderName();
    
    /**
     * Get provider version
     */
    String getProviderVersion();
}

/**
 * Transcription request
 */
class TranscriptionRequest {
    private final UUID mediaAssetId;
    private final UUID organizationId;
    private final String objectKey;
    private final String mimeType;
    private final String languageCode;
    private final String dialectId;
    private final Map<String, Object> configuration;

    public TranscriptionRequest(UUID mediaAssetId, UUID organizationId, String objectKey, String mimeType, 
                                String languageCode, String dialectId, Map<String, Object> configuration) {
        this.mediaAssetId = mediaAssetId;
        this.organizationId = organizationId;
        this.objectKey = objectKey;
        this.mimeType = mimeType;
        this.languageCode = languageCode;
        this.dialectId = dialectId;
        this.configuration = configuration;
    }

    public UUID getMediaAssetId() { return mediaAssetId; }
    public UUID getOrganizationId() { return organizationId; }
    public String getObjectKey() { return objectKey; }
    public String getMimeType() { return mimeType; }
    public String getLanguageCode() { return languageCode; }
    public String getDialectId() { return dialectId; }
    public Map<String, Object> getConfiguration() { return configuration; }
}

/**
 * Transcription result
 */
class TranscriptionResult {
    private final UUID mediaAssetId;
    private final String provider;
    private final String providerVersion;
    private final String language;
    private final String fullText;
    private final TranscriptionSegment[] segments;
    private final Instant processingTimestamp;
    private final Double overallConfidence;

    public TranscriptionResult(UUID mediaAssetId, String provider, String providerVersion, String language, 
                               String fullText, TranscriptionSegment[] segments, Instant processingTimestamp, 
                               Double overallConfidence) {
        this.mediaAssetId = mediaAssetId;
        this.provider = provider;
        this.providerVersion = providerVersion;
        this.language = language;
        this.fullText = fullText;
        this.segments = segments;
        this.processingTimestamp = processingTimestamp;
        this.overallConfidence = overallConfidence;
    }

    public UUID getMediaAssetId() { return mediaAssetId; }
    public String getProvider() { return provider; }
    public String getProviderVersion() { return providerVersion; }
    public String getLanguage() { return language; }
    public String getFullText() { return fullText; }
    public TranscriptionSegment[] getSegments() { return segments; }
    public Instant getProcessingTimestamp() { return processingTimestamp; }
    public Double getOverallConfidence() { return overallConfidence; }
}

/**
 * Transcription segment
 */
class TranscriptionSegment {
    private final Integer sequenceNumber;
    private final Long startTimeMs;
    private final Long endTimeMs;
    private final String text;
    private final String speakerLabel;
    private final Double confidence;

    public TranscriptionSegment(Integer sequenceNumber, Long startTimeMs, Long endTimeMs, 
                                String text, String speakerLabel, Double confidence) {
        this.sequenceNumber = sequenceNumber;
        this.startTimeMs = startTimeMs;
        this.endTimeMs = endTimeMs;
        this.text = text;
        this.speakerLabel = speakerLabel;
        this.confidence = confidence;
    }

    public Integer getSequenceNumber() { return sequenceNumber; }
    public Long getStartTimeMs() { return startTimeMs; }
    public Long getEndTimeMs() { return endTimeMs; }
    public String getText() { return text; }
    public String getSpeakerLabel() { return speakerLabel; }
    public Double getConfidence() { return confidence; }
}
