package com.echoarchive.interoperability.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "interoperability")
public class InteroperabilityProperties {

    private boolean enabled = true;
    private boolean oaiPmhEnabled = true;
    private boolean iiifEnabled = true;
    private boolean dublinCoreEnabled = true;
    private boolean jsonLdEnabled = true;
    private boolean requireHttpsDefault = true;
    private boolean allowLocalMockRepositories = false;
    private int connectionTimeoutMs = 5000;
    private int readTimeoutMs = 15000;
    private int maxResponseBytes = 10 * 1024 * 1024;
    private int maxRedirects = 3;
    private int harvestPageSize = 100;
    private int harvestMaxRecords = 100000;
    private boolean importRequireReview = true;
    private int exportMaxRecords = 100000;
    private int exportRetentionDays = 7;
    private String credentialMasterKey = "local-dev-only-32-byte-secret-key!";
    private boolean kafkaEnabled = false;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public boolean isOaiPmhEnabled() { return oaiPmhEnabled; }
    public void setOaiPmhEnabled(boolean oaiPmhEnabled) { this.oaiPmhEnabled = oaiPmhEnabled; }
    public boolean isIiifEnabled() { return iiifEnabled; }
    public void setIiifEnabled(boolean iiifEnabled) { this.iiifEnabled = iiifEnabled; }
    public boolean isDublinCoreEnabled() { return dublinCoreEnabled; }
    public void setDublinCoreEnabled(boolean dublinCoreEnabled) { this.dublinCoreEnabled = dublinCoreEnabled; }
    public boolean isJsonLdEnabled() { return jsonLdEnabled; }
    public void setJsonLdEnabled(boolean jsonLdEnabled) { this.jsonLdEnabled = jsonLdEnabled; }
    public boolean isRequireHttpsDefault() { return requireHttpsDefault; }
    public void setRequireHttpsDefault(boolean requireHttpsDefault) { this.requireHttpsDefault = requireHttpsDefault; }
    public boolean isAllowLocalMockRepositories() { return allowLocalMockRepositories; }
    public void setAllowLocalMockRepositories(boolean allowLocalMockRepositories) { this.allowLocalMockRepositories = allowLocalMockRepositories; }
    public int getConnectionTimeoutMs() { return connectionTimeoutMs; }
    public void setConnectionTimeoutMs(int connectionTimeoutMs) { this.connectionTimeoutMs = connectionTimeoutMs; }
    public int getReadTimeoutMs() { return readTimeoutMs; }
    public void setReadTimeoutMs(int readTimeoutMs) { this.readTimeoutMs = readTimeoutMs; }
    public int getMaxResponseBytes() { return maxResponseBytes; }
    public void setMaxResponseBytes(int maxResponseBytes) { this.maxResponseBytes = maxResponseBytes; }
    public int getMaxRedirects() { return maxRedirects; }
    public void setMaxRedirects(int maxRedirects) { this.maxRedirects = maxRedirects; }
    public int getHarvestPageSize() { return harvestPageSize; }
    public void setHarvestPageSize(int harvestPageSize) { this.harvestPageSize = harvestPageSize; }
    public int getHarvestMaxRecords() { return harvestMaxRecords; }
    public void setHarvestMaxRecords(int harvestMaxRecords) { this.harvestMaxRecords = harvestMaxRecords; }
    public boolean isImportRequireReview() { return importRequireReview; }
    public void setImportRequireReview(boolean importRequireReview) { this.importRequireReview = importRequireReview; }
    public int getExportMaxRecords() { return exportMaxRecords; }
    public void setExportMaxRecords(int exportMaxRecords) { this.exportMaxRecords = exportMaxRecords; }
    public int getExportRetentionDays() { return exportRetentionDays; }
    public void setExportRetentionDays(int exportRetentionDays) { this.exportRetentionDays = exportRetentionDays; }
    public String getCredentialMasterKey() { return credentialMasterKey; }
    public void setCredentialMasterKey(String credentialMasterKey) { this.credentialMasterKey = credentialMasterKey; }
    public boolean isKafkaEnabled() { return kafkaEnabled; }
    public void setKafkaEnabled(boolean kafkaEnabled) { this.kafkaEnabled = kafkaEnabled; }
}
