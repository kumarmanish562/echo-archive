package com.echoarchive.media.infrastructure.storage;

import java.net.URL;
import java.time.Duration;

/**
 * Presigned upload URL information
 */
public class PresignedUpload {
    private final URL uploadUrl;
    private final Duration expiration;

    public PresignedUpload(URL uploadUrl, Duration expiration) {
        this.uploadUrl = uploadUrl;
        this.expiration = expiration;
    }

    public URL getUploadUrl() {
        return uploadUrl;
    }

    public Duration getExpiration() {
        return expiration;
    }
}