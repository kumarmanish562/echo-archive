package com.echoarchive.processing.domain.adapter;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Interface for OCR providers
 */
public interface OcrProvider {
    
    /**
     * Extract text from image
     */
    OcrResult extractText(OcrRequest request);
    
    /**
     * Get provider name
     */
    String getProviderName();
    
    /**
     * Get provider version
     */
    String getProviderVersion();
    
    /**
     * Check if provider supports a language
     */
    boolean supportsLanguage(String languageCode);
}

/**
 * OCR request
 */
class OcrRequest {
    private final UUID mediaAssetId;
    private final String objectKey;
    private final String mimeType;
    private final String languageCode;
    private final Map<String, Object> configuration;

    public OcrRequest(UUID mediaAssetId, String objectKey, String mimeType, String languageCode, Map<String, Object> configuration) {
        this.mediaAssetId = mediaAssetId;
        this.objectKey = objectKey;
        this.mimeType = mimeType;
        this.languageCode = languageCode;
        this.configuration = configuration;
    }

    public UUID getMediaAssetId() { return mediaAssetId; }
    public String getObjectKey() { return objectKey; }
    public String getMimeType() { return mimeType; }
    public String getLanguageCode() { return languageCode; }
    public Map<String, Object> getConfiguration() { return configuration; }
}

/**
 * OCR result
 */
class OcrResult {
    private final UUID mediaAssetId;
    private final String provider;
    private final String providerVersion;
    private final String language;
    private final List<OcrPage> pages;
    private final Instant processingTimestamp;
    private final Double overallConfidence;

    public OcrResult(UUID mediaAssetId, String provider, String providerVersion, String language, 
                     List<OcrPage> pages, Instant processingTimestamp, Double overallConfidence) {
        this.mediaAssetId = mediaAssetId;
        this.provider = provider;
        this.providerVersion = providerVersion;
        this.language = language;
        this.pages = pages;
        this.processingTimestamp = processingTimestamp;
        this.overallConfidence = overallConfidence;
    }

    public UUID getMediaAssetId() { return mediaAssetId; }
    public String getProvider() { return provider; }
    public String getProviderVersion() { return providerVersion; }
    public String getLanguage() { return language; }
    public List<OcrPage> getPages() { return pages; }
    public Instant getProcessingTimestamp() { return processingTimestamp; }
    public Double getOverallConfidence() { return overallConfidence; }
}

/**
 * OCR page
 */
class OcrPage {
    private final int pageNumber;
    private final String text;
    private final List<OcrTextBlock> textBlocks;
    private final Double confidence;

    public OcrPage(int pageNumber, String text, List<OcrTextBlock> textBlocks, Double confidence) {
        this.pageNumber = pageNumber;
        this.text = text;
        this.textBlocks = textBlocks;
        this.confidence = confidence;
    }

    public int getPageNumber() { return pageNumber; }
    public String getText() { return text; }
    public List<OcrTextBlock> getTextBlocks() { return textBlocks; }
    public Double getConfidence() { return confidence; }
}

/**
 * OCR text block
 */
class OcrTextBlock {
    private final String text;
    private final double x;
    private final double y;
    private final double width;
    private final double height;
    private final Double confidence;

    public OcrTextBlock(String text, double x, double y, double width, double height, Double confidence) {
        this.text = text;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.confidence = confidence;
    }

    public String getText() { return text; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getWidth() { return width; }
    public double getHeight() { return height; }
    public Double getConfidence() { return confidence; }
}
