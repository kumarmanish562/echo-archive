package com.echoarchive.analytics.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "analytics")
public class AnalyticsProperties {

    private boolean enabled = true;
    private boolean eventsEnabled = true;
    private boolean aggregationEnabled = true;
    private boolean reportsEnabled = true;
    private boolean dailyAggregationEnabled = true;
    private boolean monthlyAggregationEnabled = true;
    private int defaultDateRangeDays = 30;
    private int maxDateRangeDays = 730;
    private boolean cacheEnabled = true;
    private int cacheTtlSeconds = 120;
    private int eventRetentionDays = 90;
    private int reportRetentionDays = 7;
    private int reportMaxRows = 100_000;
    private int workerConcurrency = 2;
    private int publicMinGroupSize = 5;
    private boolean kafkaEnabled = false;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public boolean isEventsEnabled() { return eventsEnabled; }
    public void setEventsEnabled(boolean eventsEnabled) { this.eventsEnabled = eventsEnabled; }
    public boolean isAggregationEnabled() { return aggregationEnabled; }
    public void setAggregationEnabled(boolean aggregationEnabled) { this.aggregationEnabled = aggregationEnabled; }
    public boolean isReportsEnabled() { return reportsEnabled; }
    public void setReportsEnabled(boolean reportsEnabled) { this.reportsEnabled = reportsEnabled; }
    public boolean isDailyAggregationEnabled() { return dailyAggregationEnabled; }
    public void setDailyAggregationEnabled(boolean dailyAggregationEnabled) { this.dailyAggregationEnabled = dailyAggregationEnabled; }
    public boolean isMonthlyAggregationEnabled() { return monthlyAggregationEnabled; }
    public void setMonthlyAggregationEnabled(boolean monthlyAggregationEnabled) { this.monthlyAggregationEnabled = monthlyAggregationEnabled; }
    public int getDefaultDateRangeDays() { return defaultDateRangeDays; }
    public void setDefaultDateRangeDays(int defaultDateRangeDays) { this.defaultDateRangeDays = defaultDateRangeDays; }
    public int getMaxDateRangeDays() { return maxDateRangeDays; }
    public void setMaxDateRangeDays(int maxDateRangeDays) { this.maxDateRangeDays = maxDateRangeDays; }
    public boolean isCacheEnabled() { return cacheEnabled; }
    public void setCacheEnabled(boolean cacheEnabled) { this.cacheEnabled = cacheEnabled; }
    public int getCacheTtlSeconds() { return cacheTtlSeconds; }
    public void setCacheTtlSeconds(int cacheTtlSeconds) { this.cacheTtlSeconds = cacheTtlSeconds; }
    public int getEventRetentionDays() { return eventRetentionDays; }
    public void setEventRetentionDays(int eventRetentionDays) { this.eventRetentionDays = eventRetentionDays; }
    public int getReportRetentionDays() { return reportRetentionDays; }
    public void setReportRetentionDays(int reportRetentionDays) { this.reportRetentionDays = reportRetentionDays; }
    public int getReportMaxRows() { return reportMaxRows; }
    public void setReportMaxRows(int reportMaxRows) { this.reportMaxRows = reportMaxRows; }
    public int getWorkerConcurrency() { return workerConcurrency; }
    public void setWorkerConcurrency(int workerConcurrency) { this.workerConcurrency = workerConcurrency; }
    public int getPublicMinGroupSize() { return publicMinGroupSize; }
    public void setPublicMinGroupSize(int publicMinGroupSize) { this.publicMinGroupSize = publicMinGroupSize; }
    public boolean isKafkaEnabled() { return kafkaEnabled; }
    public void setKafkaEnabled(boolean kafkaEnabled) { this.kafkaEnabled = kafkaEnabled; }
}
