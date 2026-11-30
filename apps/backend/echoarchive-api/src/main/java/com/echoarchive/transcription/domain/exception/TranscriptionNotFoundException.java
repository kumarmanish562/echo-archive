package com.echoarchive.transcription.domain.exception;

/**
 * Exception thrown when transcription is not found
 */
public class TranscriptionNotFoundException extends RuntimeException {
    public TranscriptionNotFoundException(UUID id) {
        super("Transcription not found: " + id);
    }
}
