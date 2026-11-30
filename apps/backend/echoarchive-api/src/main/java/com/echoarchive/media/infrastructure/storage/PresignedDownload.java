package com.echoarchive.media.infrastructure.storage;

import java.net.URL;
import java.time.Duration;

/**
 * Presigned download URL information
 */
public class PresignedDownload {
    private final URL downloadUrl;
    private final Duration expiration;

    public PresignedDownload(URL downloadUrl, Duration expiration) {
        this.downloadUrl = downloadUrl;
        this.expiration = expiration;
    }

    public URL getDownloadUrl() {
        return downloadUrl;
    }

    public Duration getExpiration() {
        return expiration;
    }
}