package com.echoarchive.ai.domain.port;

import java.util.List;

public record QuestionUnderstanding(
    String detectedLanguage,
    String responseLanguage,
    Intent intent,
    List<String> entities,
    List<String> searchQueries,
    boolean referencesConversationHistory,
    boolean needsRetrieval,
    boolean needsClarification
) {
    public enum Intent {
        CULTURAL_EXPLANATION,
        SUMMARY,
        COMPARISON,
        TIMELINE,
        SOURCE_DISCOVERY
    }
}
