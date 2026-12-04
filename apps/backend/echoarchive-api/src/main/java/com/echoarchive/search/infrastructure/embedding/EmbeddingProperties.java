package com.echoarchive.search.infrastructure.embedding;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Configuration properties for Phase 09 embedding runtime and search ranking.
 */
@ConfigurationProperties(prefix = "search.embedding")
public class EmbeddingProperties {

    private String activeProvider = "local-http";
    private int batchSize = 16;
    private int timeoutMs = 10_000;
    private int maxRetries = 3;
    private long retryBackoffMs = 300;
    private LocalHttp localHttp = new LocalHttp();
    private FeatureHash featureHash = new FeatureHash();

    public String getActiveProvider() { return activeProvider; }
    public void setActiveProvider(String activeProvider) { this.activeProvider = activeProvider; }
    public int getBatchSize() { return batchSize; }
    public void setBatchSize(int batchSize) { this.batchSize = batchSize; }
    public int getTimeoutMs() { return timeoutMs; }
    public void setTimeoutMs(int timeoutMs) { this.timeoutMs = timeoutMs; }
    public int getMaxRetries() { return maxRetries; }
    public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }
    public long getRetryBackoffMs() { return retryBackoffMs; }
    public void setRetryBackoffMs(long retryBackoffMs) { this.retryBackoffMs = retryBackoffMs; }
    public LocalHttp getLocalHttp() { return localHttp; }
    public void setLocalHttp(LocalHttp localHttp) { this.localHttp = localHttp; }
    public FeatureHash getFeatureHash() { return featureHash; }
    public void setFeatureHash(FeatureHash featureHash) { this.featureHash = featureHash; }

    public static class LocalHttp {
        private String baseUrl = "http://localhost:11434";
        private String endpointPath = "/api/embed";
        private String apiStyle = "ollama";
        private String modelName = "nomic-embed-text";
        private String modelVersion = "1.0.0";
        private int dimension = 768;
        private Set<String> supportedLanguages = new LinkedHashSet<>(Set.of("en", "hi", "hne", "mr", "sa", "ta", "te", "bn", "gu", "kn", "ml", "or", "pa", "ur"));

        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public String getEndpointPath() { return endpointPath; }
        public void setEndpointPath(String endpointPath) { this.endpointPath = endpointPath; }
        public String getApiStyle() { return apiStyle; }
        public void setApiStyle(String apiStyle) { this.apiStyle = apiStyle; }
        public String getModelName() { return modelName; }
        public void setModelName(String modelName) { this.modelName = modelName; }
        public String getModelVersion() { return modelVersion; }
        public void setModelVersion(String modelVersion) { this.modelVersion = modelVersion; }
        public int getDimension() { return dimension; }
        public void setDimension(int dimension) { this.dimension = dimension; }
        public Set<String> getSupportedLanguages() { return supportedLanguages; }
        public void setSupportedLanguages(Set<String> supportedLanguages) { this.supportedLanguages = supportedLanguages; }
    }

    public static class FeatureHash {
        private String modelName = "unicode-ngram-hash";
        private String modelVersion = "1.0.0";
        private int dimension = 384;
        private Set<String> supportedLanguages = new LinkedHashSet<>(Set.of("en", "hi", "hne", "mr", "sa", "ta", "te", "bn", "gu", "kn", "ml", "or", "pa", "ur"));

        public String getModelName() { return modelName; }
        public void setModelName(String modelName) { this.modelName = modelName; }
        public String getModelVersion() { return modelVersion; }
        public void setModelVersion(String modelVersion) { this.modelVersion = modelVersion; }
        public int getDimension() { return dimension; }
        public void setDimension(int dimension) { this.dimension = dimension; }
        public Set<String> getSupportedLanguages() { return supportedLanguages; }
        public void setSupportedLanguages(Set<String> supportedLanguages) { this.supportedLanguages = supportedLanguages; }
    }
}
