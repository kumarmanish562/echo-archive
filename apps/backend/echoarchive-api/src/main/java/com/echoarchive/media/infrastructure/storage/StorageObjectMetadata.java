package com.echoarchive.media.infrastructure.storage;

import java.time.Instant;

/**
 * Object storage metadata
 */
public class StorageObjectMetadata {
    private final String objectKey;
    private final String contentType;
    private final long size;
    private final String etag;
    private final Instant lastModified;

    public StorageObjectMetadata(String objectKey, String contentType, long size, String etag, Instant lastModified) {
        this.objectKey = objectKey;
        this.contentType = contentType;
        this.size = size;
        this.etag = etag;
        this.lastModified = lastModified;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSize() {
        return size;
    }

    public String getEtag() {
        return etag;
    }

    public Instant getLastModified() {
        return lastModified;
    }
}
