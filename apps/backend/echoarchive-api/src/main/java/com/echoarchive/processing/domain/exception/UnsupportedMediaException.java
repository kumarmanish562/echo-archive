package com.echoarchive.processing.domain.exception;

/**
 * Exception thrown when media type is not supported
 */
public class UnsupportedMediaException extends RuntimeException {
    private final String mediaType;
    private final String mimeType;

    public UnsupportedMediaException(String mediaType, String mimeType) {
        super("Unsupported media type: " + mediaType + ", mime type: " + mimeType);
        this.mediaType = mediaType;
        this.mimeType = mimeType;
    }

    public String getMediaType() {
        return mediaType;
    }

    public String getMimeType() {
        return mimeType;
    }
}
