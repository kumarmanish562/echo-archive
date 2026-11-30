package com.echoarchive.processing.domain.model;

/**
 * Processing type enumeration
 */
public enum ProcessingType {
    METADATA_EXTRACTION("METADATA_EXTRACTION"),
    TEXT_EXTRACTION("TEXT_EXTRACTION"),
    OCR_PROCESSING("OCR_PROCESSING"),
    SPEECH_TO_TEXT("SPEECH_TO_TEXT"),
    IMAGE_ANALYSIS("IMAGE_ANALYSIS"),
    AUDIO_ANALYSIS("AUDIO_ANALYSIS"),
    VIDEO_ANALYSIS("VIDEO_ANALYSIS");

    private final String code;

    ProcessingType(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static ProcessingType fromCode(String code) {
        for (ProcessingType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown processing type: " + code);
    }
}
