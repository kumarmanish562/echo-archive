package com.echoarchive.media.domain.model;

/**
 * Media policy for access control
 */
public class MediaPolicy {
    private final boolean allowDownload;
    private final boolean allowModification;
    private final boolean allowCommercialUse;
    private final int maxDownloadRate;
    private final int maxConcurrentStreams;

    private MediaPolicy(Builder builder) {
        this.allowDownload = builder.allowDownload;
        this.allowModification = builder.allowModification;
        this.allowCommercialUse = builder.allowCommercialUse;
        this.maxDownloadRate = builder.maxDownloadRate;
        this.maxConcurrentStreams = builder.maxConcurrentStreams;
    }

    public boolean isAllowDownload() {
        return allowDownload;
    }

    public boolean isAllowModification() {
        return allowModification;
    }

    public boolean isAllowCommercialUse() {
        return allowCommercialUse;
    }

    public int getMaxDownloadRate() {
        return maxDownloadRate;
    }

    public int getMaxConcurrentStreams() {
        return maxConcurrentStreams;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private boolean allowDownload = true;
        private boolean allowModification = false;
        private boolean allowCommercialUse = false;
        private int maxDownloadRate = -1;
        private int maxConcurrentStreams = -1;

        public Builder allowDownload(boolean allowDownload) {
            this.allowDownload = allowDownload;
            return this;
        }

        public Builder allowModification(boolean allowModification) {
            this.allowModification = allowModification;
            return this;
        }

        public Builder allowCommercialUse(boolean allowCommercialUse) {
            this.allowCommercialUse = allowCommercialUse;
            return this;
        }

        public Builder maxDownloadRate(int maxDownloadRate) {
            this.maxDownloadRate = maxDownloadRate;
            return this;
        }

        public Builder maxConcurrentStreams(int maxConcurrentStreams) {
            this.maxConcurrentStreams = maxConcurrentStreams;
            return this;
        }

        public MediaPolicy build() {
            return new MediaPolicy(this);
        }
    }
}
