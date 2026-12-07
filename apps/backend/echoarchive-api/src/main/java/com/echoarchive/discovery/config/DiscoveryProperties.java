package com.echoarchive.discovery.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Runtime configuration properties for Cultural Timeline & Geospatial Discovery.
 */
@ConfigurationProperties(prefix = "discovery")
public class DiscoveryProperties {

    private boolean enabled = true;
    private boolean geographicEnabled = true;
    private boolean timelineEnabled = true;
    private boolean relationshipsEnabled = true;
    private boolean postgisEnabled = true;
    private MapConfig map = new MapConfig();
    private TimelineConfig timeline = new TimelineConfig();
    private PrivacyConfig privacy = new PrivacyConfig();
    private CacheConfig cache = new CacheConfig();

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public boolean isGeographicEnabled() { return geographicEnabled; }
    public void setGeographicEnabled(boolean geographicEnabled) { this.geographicEnabled = geographicEnabled; }
    public boolean isTimelineEnabled() { return timelineEnabled; }
    public void setTimelineEnabled(boolean timelineEnabled) { this.timelineEnabled = timelineEnabled; }
    public boolean isRelationshipsEnabled() { return relationshipsEnabled; }
    public void setRelationshipsEnabled(boolean relationshipsEnabled) { this.relationshipsEnabled = relationshipsEnabled; }
    public boolean isPostgisEnabled() { return postgisEnabled; }
    public void setPostgisEnabled(boolean postgisEnabled) { this.postgisEnabled = postgisEnabled; }
    public MapConfig getMap() { return map; }
    public void setMap(MapConfig map) { this.map = map; }
    public TimelineConfig getTimeline() { return timeline; }
    public void setTimeline(TimelineConfig timeline) { this.timeline = timeline; }
    public PrivacyConfig getPrivacy() { return privacy; }
    public void setPrivacy(PrivacyConfig privacy) { this.privacy = privacy; }
    public CacheConfig getCache() { return cache; }
    public void setCache(CacheConfig cache) { this.cache = cache; }

    public static class MapConfig {
        private int defaultZoom = 5;
        private int maxFeatures = 500;
        private boolean clusteringEnabled = true;
        private double clusterGridDegrees = 1.0;
        private double maxBoundingBoxSpanDeg = 360.0;

        public int getDefaultZoom() { return defaultZoom; }
        public void setDefaultZoom(int defaultZoom) { this.defaultZoom = defaultZoom; }
        public int getMaxFeatures() { return maxFeatures; }
        public void setMaxFeatures(int maxFeatures) { this.maxFeatures = maxFeatures; }
        public boolean isClusteringEnabled() { return clusteringEnabled; }
        public void setClusteringEnabled(boolean clusteringEnabled) { this.clusteringEnabled = clusteringEnabled; }
        public double getClusterGridDegrees() { return clusterGridDegrees; }
        public void setClusterGridDegrees(double clusterGridDegrees) { this.clusterGridDegrees = clusterGridDegrees; }
        public double getMaxBoundingBoxSpanDeg() { return maxBoundingBoxSpanDeg; }
        public void setMaxBoundingBoxSpanDeg(double maxBoundingBoxSpanDeg) { this.maxBoundingBoxSpanDeg = maxBoundingBoxSpanDeg; }
    }

    public static class TimelineConfig {
        private int defaultPageSize = 50;
        private int maxPageSize = 200;

        public int getDefaultPageSize() { return defaultPageSize; }
        public void setDefaultPageSize(int defaultPageSize) { this.defaultPageSize = defaultPageSize; }
        public int getMaxPageSize() { return maxPageSize; }
        public void setMaxPageSize(int maxPageSize) { this.maxPageSize = maxPageSize; }
    }

    public static class PrivacyConfig {
        private boolean enabled = true;
        private String publicDefault = "RESTRICTED";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getPublicDefault() { return publicDefault; }
        public void setPublicDefault(String publicDefault) { this.publicDefault = publicDefault; }
    }

    public static class CacheConfig {
        private boolean enabled = true;
        private int ttlSeconds = 120;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public int getTtlSeconds() { return ttlSeconds; }
        public void setTtlSeconds(int ttlSeconds) { this.ttlSeconds = ttlSeconds; }
    }
}
