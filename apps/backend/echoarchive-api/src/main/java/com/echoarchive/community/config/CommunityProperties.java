package com.echoarchive.community.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "community")
public class CommunityProperties {

    private boolean enabled = true;
    private boolean discussionsEnabled = true;
    private boolean annotationsEnabled = true;
    private boolean contributionsEnabled = true;
    private boolean reviewEnabled = true;
    private boolean moderationEnabled = true;
    private boolean notificationEnabled = true;
    private boolean reputationEnabled = true;
    private int maxCommentLength = 5000;
    private int maxDiscussionTitleLength = 250;
    private int maxThreadDepth = 5;
    private String defaultVisibility = "ORGANIZATION";
    private boolean requireReviewForContributions = true;
    private boolean allowSelfApproval = false;
    private int rateLimitPerMinuteUser = 30;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public boolean isDiscussionsEnabled() { return discussionsEnabled; }
    public void setDiscussionsEnabled(boolean discussionsEnabled) { this.discussionsEnabled = discussionsEnabled; }
    public boolean isAnnotationsEnabled() { return annotationsEnabled; }
    public void setAnnotationsEnabled(boolean annotationsEnabled) { this.annotationsEnabled = annotationsEnabled; }
    public boolean isContributionsEnabled() { return contributionsEnabled; }
    public void setContributionsEnabled(boolean contributionsEnabled) { this.contributionsEnabled = contributionsEnabled; }
    public boolean isReviewEnabled() { return reviewEnabled; }
    public void setReviewEnabled(boolean reviewEnabled) { this.reviewEnabled = reviewEnabled; }
    public boolean isModerationEnabled() { return moderationEnabled; }
    public void setModerationEnabled(boolean moderationEnabled) { this.moderationEnabled = moderationEnabled; }
    public boolean isNotificationEnabled() { return notificationEnabled; }
    public void setNotificationEnabled(boolean notificationEnabled) { this.notificationEnabled = notificationEnabled; }
    public boolean isReputationEnabled() { return reputationEnabled; }
    public void setReputationEnabled(boolean reputationEnabled) { this.reputationEnabled = reputationEnabled; }
    public int getMaxCommentLength() { return maxCommentLength; }
    public void setMaxCommentLength(int maxCommentLength) { this.maxCommentLength = maxCommentLength; }
    public int getMaxDiscussionTitleLength() { return maxDiscussionTitleLength; }
    public void setMaxDiscussionTitleLength(int maxDiscussionTitleLength) { this.maxDiscussionTitleLength = maxDiscussionTitleLength; }
    public int getMaxThreadDepth() { return maxThreadDepth; }
    public void setMaxThreadDepth(int maxThreadDepth) { this.maxThreadDepth = maxThreadDepth; }
    public String getDefaultVisibility() { return defaultVisibility; }
    public void setDefaultVisibility(String defaultVisibility) { this.defaultVisibility = defaultVisibility; }
    public boolean isRequireReviewForContributions() { return requireReviewForContributions; }
    public void setRequireReviewForContributions(boolean requireReviewForContributions) { this.requireReviewForContributions = requireReviewForContributions; }
    public boolean isAllowSelfApproval() { return allowSelfApproval; }
    public void setAllowSelfApproval(boolean allowSelfApproval) { this.allowSelfApproval = allowSelfApproval; }
    public int getRateLimitPerMinuteUser() { return rateLimitPerMinuteUser; }
    public void setRateLimitPerMinuteUser(int rateLimitPerMinuteUser) { this.rateLimitPerMinuteUser = rateLimitPerMinuteUser; }
}
