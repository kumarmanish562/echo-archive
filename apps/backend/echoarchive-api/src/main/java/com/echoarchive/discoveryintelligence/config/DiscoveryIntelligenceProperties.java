package com.echoarchive.discoveryintelligence.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Runtime configuration properties for Advanced AI Intelligence & Personalized Cultural Discovery.
 */
@ConfigurationProperties(prefix = "discovery-intelligence")
public class DiscoveryIntelligenceProperties {

    private boolean enabled = true;
    private int maxRecommendations = 20;
    private int maxSameCollection = 3;
    private int maxGraphDepth = 3;
    private boolean allowAiExplanationPolish = false;
    private boolean kafkaEnabled = false;
    private CacheConfig cache = new CacheConfig();
    private WeightsConfig weights = new WeightsConfig();

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public int getMaxRecommendations() { return maxRecommendations; }
    public void setMaxRecommendations(int maxRecommendations) { this.maxRecommendations = maxRecommendations; }
    public int getMaxSameCollection() { return maxSameCollection; }
    public void setMaxSameCollection(int maxSameCollection) { this.maxSameCollection = maxSameCollection; }
    public int getMaxGraphDepth() { return maxGraphDepth; }
    public void setMaxGraphDepth(int maxGraphDepth) { this.maxGraphDepth = maxGraphDepth; }
    public boolean isAllowAiExplanationPolish() { return allowAiExplanationPolish; }
    public void setAllowAiExplanationPolish(boolean allowAiExplanationPolish) { this.allowAiExplanationPolish = allowAiExplanationPolish; }
    public boolean isKafkaEnabled() { return kafkaEnabled; }
    public void setKafkaEnabled(boolean kafkaEnabled) { this.kafkaEnabled = kafkaEnabled; }
    public CacheConfig getCache() { return cache; }
    public void setCache(CacheConfig cache) { this.cache = cache; }
    public WeightsConfig getWeights() { return weights; }
    public void setWeights(WeightsConfig weights) { this.weights = weights; }

    public static class CacheConfig {
        private boolean enabled = true;
        private int ttlSeconds = 120;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public int getTtlSeconds() { return ttlSeconds; }
        public void setTtlSeconds(int ttlSeconds) { this.ttlSeconds = ttlSeconds; }
    }

    public static class WeightsConfig {
        private double semantic = 0.35;
        private double relationship = 0.25;
        private double language = 0.15;
        private double period = 0.10;
        private double category = 0.08;
        private double geographic = 0.07;

        public double getSemantic() { return semantic; }
        public void setSemantic(double semantic) { this.semantic = semantic; }
        public double getRelationship() { return relationship; }
        public void setRelationship(double relationship) { this.relationship = relationship; }
        public double getLanguage() { return language; }
        public void setLanguage(double language) { this.language = language; }
        public double getPeriod() { return period; }
        public void setPeriod(double period) { this.period = period; }
        public double getCategory() { return category; }
        public void setCategory(double category) { this.category = category; }
        public double getGeographic() { return geographic; }
        public void setGeographic(double geographic) { this.geographic = geographic; }
    }
}
