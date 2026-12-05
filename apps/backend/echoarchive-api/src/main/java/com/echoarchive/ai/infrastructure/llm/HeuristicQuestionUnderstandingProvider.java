package com.echoarchive.ai.infrastructure.llm;

import com.echoarchive.ai.domain.port.QuestionUnderstanding;
import com.echoarchive.ai.domain.port.QuestionUnderstanding.Intent;
import com.echoarchive.ai.domain.port.QuestionUnderstandingProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic multilingual question understanding provider supporting script/language
 * detection, follow-up query contextualization, and multi-query splitting for comparisons.
 */
@Component
public class HeuristicQuestionUnderstandingProvider implements QuestionUnderstandingProvider {

    private static final Pattern COMPARE_SPLIT = Pattern.compile("(?i)\\b(?:between|compare|vs\\.?|versus|and)\\b");
    private static final Pattern PRONOUN_FOLLOWUP = Pattern.compile("(?i)\\b(this|that|these|those|they|their|its|same|more|districts|variations|follow[- ]?up)\\b");
    private static final Set<String> STOPWORDS = Set.of(
        "what", "which", "when", "where", "how", "does", "about", "explain", "describe",
        "compare", "differences", "between", "traditional", "tradition", "archive", "show",
        "sources", "supporting", "these", "those", "their", "history", "please", "summarize"
    );

    @Override
    public QuestionUnderstanding understand(String question, String conversationContext) {
        String raw = question == null ? "" : question.trim();
        String detectedLanguage = detectLanguage(raw);
        Intent intent = detectIntent(raw);
        boolean referencesHistory = conversationContext != null && !conversationContext.isBlank()
            && (PRONOUN_FOLLOWUP.matcher(raw).find() || raw.split("\\s+").length <= 6);

        List<String> entities = extractKeyTerms(raw);
        List<String> queries = new ArrayList<>();

        String effectiveQuery = raw;
        if (referencesHistory && conversationContext != null && !conversationContext.isBlank()) {
            String topicHint = summarizeContextTerms(conversationContext);
            if (!topicHint.isBlank()) {
                effectiveQuery = raw + " " + topicHint;
            }
        }
        queries.add(effectiveQuery);

        if (intent == Intent.COMPARISON) {
            Matcher splitMatcher = COMPARE_SPLIT.matcher(raw);
            if (splitMatcher.find()) {
                String[] parts = COMPARE_SPLIT.split(raw);
                for (String p : parts) {
                    String trimmed = p.trim();
                    if (trimmed.length() >= 8 && queries.size() < 3) {
                        queries.add(trimmed);
                    }
                }
            }
        }

        boolean needsClarification = raw.isBlank() || (raw.length() < 3 && (conversationContext == null || conversationContext.isBlank()));

        return new QuestionUnderstanding(
            detectedLanguage,
            detectedLanguage,
            intent,
            entities,
            List.copyOf(new LinkedHashSet<>(queries)),
            referencesHistory,
            !needsClarification,
            needsClarification
        );
    }

    public String detectLanguage(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= '\u0900' && c <= '\u097F') {
                String lower = text.toLowerCase(Locale.ROOT);
                if (lower.contains("छत्तीसगढ़") || lower.contains("मोर") || lower.contains("पंडवानी") || lower.contains("सुआ")) {
                    return "hne";
                }
                return "hi";
            }
            if (c >= '\u0B80' && c <= '\u0BFF') return "ta";
            if (c >= '\u0C00' && c <= '\u0C7F') return "te";
            if (c >= '\u0980' && c <= '\u09FF') return "bn";
            if (c >= '\u0600' && c <= '\u06FF') return "ur";
        }
        return "en";
    }

    private Intent detectIntent(String question) {
        String q = question.toLowerCase(Locale.ROOT);
        if (q.contains("compare") || q.contains("difference") || q.contains("versus") || q.contains(" vs ")) {
            return Intent.COMPARISON;
        }
        if (q.contains("summarize") || q.contains("summary") || q.contains("संक्षेप") || q.contains("सारांश")) {
            return Intent.SUMMARY;
        }
        if (q.contains("timeline") || q.contains("when did") || q.contains("century") || q.contains("period") || q.contains("chronolog")) {
            return Intent.TIMELINE;
        }
        if (q.contains("show me source") || q.contains("find oral") || q.contains("which record") || q.contains("cite")) {
            return Intent.SOURCE_DISCOVERY;
        }
        return Intent.CULTURAL_EXPLANATION;
    }

    private List<String> extractKeyTerms(String text) {
        return Arrays.stream(text.replaceAll("[\\p{Punct}&&[^'-]]", " ").split("\\s+"))
            .map(String::trim)
            .filter(t -> t.length() >= 3 && !STOPWORDS.contains(t.toLowerCase(Locale.ROOT)))
            .distinct()
            .limit(8)
            .toList();
    }

    private String summarizeContextTerms(String conversationContext) {
        return Arrays.stream(conversationContext.replaceAll("[\\p{Punct}&&[^'-]]", " ").split("\\s+"))
            .map(String::trim)
            .filter(t -> t.length() >= 4 && !STOPWORDS.contains(t.toLowerCase(Locale.ROOT)))
            .distinct()
            .limit(5)
            .reduce((a, b) -> a + " " + b)
            .orElse("");
    }
}
