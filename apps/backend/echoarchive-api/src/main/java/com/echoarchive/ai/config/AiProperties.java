package com.echoarchive.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@ConfigurationProperties(prefix = "echo.ai")
public class AiProperties {

    private boolean enabled = true;
    private String provider = "ollama";
    private String baseUrl = "http://localhost:11434";
    private String model = "qwen2.5:7b-instruct";
    private int requestTimeoutMs = 60000;
    private int maxRetries = 1;
    private int maxQuestionLength = 1000;
    private int maxOutputTokens = 1500;
    private int conversationHistoryLimit = 10;
    private int maxEvidenceItems = 8;
    private int maxContextTokens = 6000;
    private boolean citationValidationEnabled = true;
    private boolean requireGroundedAnswers = true;
    private boolean streamingEnabled = false;
    private int rateLimitPerMinuteUser = 20;
    private int rateLimitPerMinuteOrg = 120;
    private boolean requireExplicitAiOptInForPublic = false;
    private boolean allowExternalProviderForRestricted = false;
    private String promptVersion = "answer-generation-v1";
    private String supportedLanguages = "en,hi,hne,mr,sa,ta,te,bn,ur";

    public Set<String> supportedLanguageSet() {
        return Arrays.stream(supportedLanguages.split(","))
            .map(String::trim)
            .filter(s -> !s.isBlank())
            .collect(Collectors.toSet());
    }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public int getRequestTimeoutMs() { return requestTimeoutMs; }
    public void setRequestTimeoutMs(int requestTimeoutMs) { this.requestTimeoutMs = requestTimeoutMs; }
    public int getMaxRetries() { return maxRetries; }
    public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }
    public int getMaxQuestionLength() { return maxQuestionLength; }
    public void setMaxQuestionLength(int maxQuestionLength) { this.maxQuestionLength = maxQuestionLength; }
    public int getMaxOutputTokens() { return maxOutputTokens; }
    public void setMaxOutputTokens(int maxOutputTokens) { this.maxOutputTokens = maxOutputTokens; }
    public int getConversationHistoryLimit() { return conversationHistoryLimit; }
    public void setConversationHistoryLimit(int conversationHistoryLimit) { this.conversationHistoryLimit = conversationHistoryLimit; }
    public int getMaxEvidenceItems() { return maxEvidenceItems; }
    public void setMaxEvidenceItems(int maxEvidenceItems) { this.maxEvidenceItems = maxEvidenceItems; }
    public int getMaxContextTokens() { return maxContextTokens; }
    public void setMaxContextTokens(int maxContextTokens) { this.maxContextTokens = maxContextTokens; }
    public boolean isCitationValidationEnabled() { return citationValidationEnabled; }
    public void setCitationValidationEnabled(boolean citationValidationEnabled) { this.citationValidationEnabled = citationValidationEnabled; }
    public boolean isRequireGroundedAnswers() { return requireGroundedAnswers; }
    public void setRequireGroundedAnswers(boolean requireGroundedAnswers) { this.requireGroundedAnswers = requireGroundedAnswers; }
    public boolean isStreamingEnabled() { return streamingEnabled; }
    public void setStreamingEnabled(boolean streamingEnabled) { this.streamingEnabled = streamingEnabled; }
    public int getRateLimitPerMinuteUser() { return rateLimitPerMinuteUser; }
    public void setRateLimitPerMinuteUser(int rateLimitPerMinuteUser) { this.rateLimitPerMinuteUser = rateLimitPerMinuteUser; }
    public int getRateLimitPerMinuteOrg() { return rateLimitPerMinuteOrg; }
    public void setRateLimitPerMinuteOrg(int rateLimitPerMinuteOrg) { this.rateLimitPerMinuteOrg = rateLimitPerMinuteOrg; }
    public boolean isRequireExplicitAiOptInForPublic() { return requireExplicitAiOptInForPublic; }
    public void setRequireExplicitAiOptInForPublic(boolean requireExplicitAiOptInForPublic) { this.requireExplicitAiOptInForPublic = requireExplicitAiOptInForPublic; }
    public boolean isAllowExternalProviderForRestricted() { return allowExternalProviderForRestricted; }
    public void setAllowExternalProviderForRestricted(boolean allowExternalProviderForRestricted) { this.allowExternalProviderForRestricted = allowExternalProviderForRestricted; }
    public String getPromptVersion() { return promptVersion; }
    public void setPromptVersion(String promptVersion) { this.promptVersion = promptVersion; }
    public String getSupportedLanguages() { return supportedLanguages; }
    public void setSupportedLanguages(String supportedLanguages) { this.supportedLanguages = supportedLanguages; }
}
