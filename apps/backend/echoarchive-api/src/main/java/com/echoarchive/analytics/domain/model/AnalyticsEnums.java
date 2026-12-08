package com.echoarchive.analytics.domain.model;

public final class AnalyticsEnums {

    private AnalyticsEnums() {}

    public enum AnalyticsScope {
        ORGANIZATION,
        PLATFORM,
        PUBLIC
    }

    public enum PeriodType {
        DAILY,
        MONTHLY
    }

    public enum AnalyticsEventType {
        ARCHIVE_RECORD_CREATED,
        ARCHIVE_RECORD_PUBLISHED,
        ARCHIVE_RECORD_VIEWED,
        MEDIA_ASSET_UPLOADED,
        MEDIA_PROCESSING_COMPLETED,
        MEDIA_PROCESSING_FAILED,
        TRANSCRIPTION_APPROVED,
        TRANSLATION_APPROVED,
        COMMUNITY_CONTRIBUTION_SUBMITTED,
        COMMUNITY_CONTRIBUTION_APPROVED,
        COMMUNITY_DISCUSSION_CREATED,
        SEARCH_PERFORMED,
        SEARCH_FEEDBACK_SUBMITTED,
        AI_QUESTION_SUBMITTED,
        AI_ANSWER_FEEDBACK_SUBMITTED,
        SOURCE_OPENED,
        REPORT_GENERATED
    }

    public enum ReportFormat {
        CSV,
        PDF
    }

    public enum ReportTemplate {
        ORGANIZATION_MONTHLY,
        COLLECTION_PRESERVATION,
        LANGUAGE_COVERAGE,
        GEOGRAPHIC_COVERAGE,
        COMMUNITY_IMPACT,
        AI_DISCOVERY_QUALITY,
        PLATFORM_OPERATIONAL
    }

    public enum ReportJobStatus {
        REQUESTED,
        VALIDATING,
        QUEUED,
        GENERATING,
        COMPLETED,
        FAILED,
        EXPIRED
    }

    public enum AggregationJobStatus {
        QUEUED,
        RUNNING,
        COMPLETED,
        FAILED
    }

    public static class AnalyticsNotFoundException extends RuntimeException {
        public AnalyticsNotFoundException(String message) {
            super(message);
        }
    }

    public static class AnalyticsConflictException extends RuntimeException {
        public AnalyticsConflictException(String message) {
            super(message);
        }
    }
}
