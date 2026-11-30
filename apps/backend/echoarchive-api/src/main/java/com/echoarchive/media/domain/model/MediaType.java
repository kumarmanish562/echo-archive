package com.echoarchive.media.domain.model;

/**
 * Media type enumeration
 */
public enum MediaType {
    IMAGE("image"),
    VIDEO("video"),
    AUDIO("audio"),
    DOCUMENT("document"),
    MODEL_3D("3d-model");

    private final String code;

    MediaType(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static MediaType fromCode(String code) {
        for (MediaType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown media type: " + code);
    }
}
