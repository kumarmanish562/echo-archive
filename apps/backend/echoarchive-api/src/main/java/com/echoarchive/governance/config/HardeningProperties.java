package com.echoarchive.governance.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "hardening")
public class HardeningProperties {

    private boolean securityHeadersEnabled = true;
    private RateLimitConfig rateLimit = new RateLimitConfig();
    private RequestValidationConfig requestValidation = new RequestValidationConfig();
    private CorsConfig cors = new CorsConfig();
    private ReliabilityConfig reliability = new ReliabilityConfig();
    private ObservabilityConfig observability = new ObservabilityConfig();

    public boolean isSecurityHeadersEnabled() { return securityHeadersEnabled; }
    public void setSecurityHeadersEnabled(boolean securityHeadersEnabled) { this.securityHeadersEnabled = securityHeadersEnabled; }
    public RateLimitConfig getRateLimit() { return rateLimit; }
    public void setRateLimit(RateLimitConfig rateLimit) { this.rateLimit = rateLimit; }
    public RequestValidationConfig getRequestValidation() { return requestValidation; }
    public void setRequestValidation(RequestValidationConfig requestValidation) { this.requestValidation = requestValidation; }
    public CorsConfig getCors() { return cors; }
    public void setCors(CorsConfig cors) { this.cors = cors; }
    public ReliabilityConfig getReliability() { return reliability; }
    public void setReliability(ReliabilityConfig reliability) { this.reliability = reliability; }
    public ObservabilityConfig getObservability() { return observability; }
    public void setObservability(ObservabilityConfig observability) { this.observability = observability; }

    public static class RateLimitConfig {
        private boolean enabled = true;
        private int authPerMinute = 10;
        private int searchPerMinute = 60;
        private int readPerMinute = 120;
        private int writePerMinute = 30;
        private int exportPerHour = 5;
        private int aiPerMinute = 20;
        private int uploadPerMinute = 10;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public int getAuthPerMinute() { return authPerMinute; }
        public void setAuthPerMinute(int authPerMinute) { this.authPerMinute = authPerMinute; }
        public int getSearchPerMinute() { return searchPerMinute; }
        public void setSearchPerMinute(int searchPerMinute) { this.searchPerMinute = searchPerMinute; }
        public int getReadPerMinute() { return readPerMinute; }
        public void setReadPerMinute(int readPerMinute) { this.readPerMinute = readPerMinute; }
        public int getWritePerMinute() { return writePerMinute; }
        public void setWritePerMinute(int writePerMinute) { this.writePerMinute = writePerMinute; }
        public int getExportPerHour() { return exportPerHour; }
        public void setExportPerHour(int exportPerHour) { this.exportPerHour = exportPerHour; }
        public int getAiPerMinute() { return aiPerMinute; }
        public void setAiPerMinute(int aiPerMinute) { this.aiPerMinute = aiPerMinute; }
        public int getUploadPerMinute() { return uploadPerMinute; }
        public void setUploadPerMinute(int uploadPerMinute) { this.uploadPerMinute = uploadPerMinute; }
    }

    public static class RequestValidationConfig {
        private int maxPageSize = 100;
        private long maxZipUncompressedBytes = 50L * 1024L * 1024L;
        private int maxZipEntries = 500;
        private int maxZipCompressionRatio = 100;

        public int getMaxPageSize() { return maxPageSize; }
        public void setMaxPageSize(int maxPageSize) { this.maxPageSize = maxPageSize; }
        public long getMaxZipUncompressedBytes() { return maxZipUncompressedBytes; }
        public void setMaxZipUncompressedBytes(long maxZipUncompressedBytes) { this.maxZipUncompressedBytes = maxZipUncompressedBytes; }
        public int getMaxZipEntries() { return maxZipEntries; }
        public void setMaxZipEntries(int maxZipEntries) { this.maxZipEntries = maxZipEntries; }
        public int getMaxZipCompressionRatio() { return maxZipCompressionRatio; }
        public void setMaxZipCompressionRatio(int maxZipCompressionRatio) { this.maxZipCompressionRatio = maxZipCompressionRatio; }
    }

    public static class CorsConfig {
        private List<String> allowedOrigins = List.of("http://localhost:5173", "http://localhost:19006");

        public List<String> getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(List<String> allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }

    public static class ReliabilityConfig {
        private int jobMaxAttempts = 5;
        private int heartbeatTimeoutSeconds = 120;

        public int getJobMaxAttempts() { return jobMaxAttempts; }
        public void setJobMaxAttempts(int jobMaxAttempts) { this.jobMaxAttempts = jobMaxAttempts; }
        public int getHeartbeatTimeoutSeconds() { return heartbeatTimeoutSeconds; }
        public void setHeartbeatTimeoutSeconds(int heartbeatTimeoutSeconds) { this.heartbeatTimeoutSeconds = heartbeatTimeoutSeconds; }
    }

    public static class ObservabilityConfig {
        private boolean structuredLoggingEnabled = true;
        private boolean redactSensitiveFields = true;

        public boolean isStructuredLoggingEnabled() { return structuredLoggingEnabled; }
        public void setStructuredLoggingEnabled(boolean structuredLoggingEnabled) { this.structuredLoggingEnabled = structuredLoggingEnabled; }
        public boolean isRedactSensitiveFields() { return redactSensitiveFields; }
        public void setRedactSensitiveFields(boolean redactSensitiveFields) { this.redactSensitiveFields = redactSensitiveFields; }
    }
}
