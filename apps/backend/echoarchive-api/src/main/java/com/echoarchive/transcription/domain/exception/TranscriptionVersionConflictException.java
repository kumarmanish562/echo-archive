package com.echoarchive.transcription.domain.exception;

/**
 * Exception thrown when transcription version conflict occurs
 */
public class TranscriptionVersionConflictException extends RuntimeException {
    public TranscriptionVersionConflictException(UUID transcriptionId, int expectedVersion, int actualVersion) {
        super("Version conflict for transcription " + transcriptionId + 
              ". Expected version " + expectedVersion + ", but found " + actualVersion);
    }
}
