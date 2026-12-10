package com.echoarchive.interoperability.application.mapping;

import com.echoarchive.interoperability.domain.model.InteroperabilityModels.*;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Configurable field mapping and normalization engine transforming external metadata
 * (Dublin Core, JSON-LD, IIIF) into EchoArchive candidate records without discarding unknown fields.
 */
@Component
public class MetadataMappingEngine {

    private static final Map<String, String> LANGUAGE_ALIASES = Map.ofEntries(
        Map.entry("english", "en"), Map.entry("eng", "en"), Map.entry("en", "en"),
        Map.entry("hindi", "hi"), Map.entry("hin", "hi"), Map.entry("hi", "hi"),
        Map.entry("chhattisgarhi", "hne"), Map.entry("hne", "hne"),
        Map.entry("marathi", "mr"), Map.entry("mar", "mr"), Map.entry("mr", "mr"),
        Map.entry("sanskrit", "sa"), Map.entry("san", "sa"), Map.entry("sa", "sa"),
        Map.entry("tamil", "ta"), Map.entry("tam", "ta"), Map.entry("ta", "ta"),
        Map.entry("telugu", "te"), Map.entry("tel", "te"), Map.entry("te", "te"),
        Map.entry("bengali", "bn"), Map.entry("ben", "bn"), Map.entry("bn", "bn"),
        Map.entry("urdu", "ur"), Map.entry("urd", "ur"), Map.entry("ur", "ur")
    );

    private static final Pattern EXACT_YEAR_OR_ISO = Pattern.compile("^\\d{4}(-\\d{2}-\\d{2})?$");
    private static final Pattern YEAR_RANGE = Pattern.compile("^\\d{4}\\s*[-–]\\s*\\d{4}$");

    public MappingResult normalizeAndMap(
        HarvestedItem item,
        String defaultLanguage,
        MetadataMappingProfile customProfile
    ) {
        Map<String, Object> source = item.parsedFields() != null ? item.parsedFields() : Map.of();
        Map<String, Object> unknown = new LinkedHashMap<>(item.unknownFields() != null ? item.unknownFields() : Map.of());
        Map<String, Object> mapped = new LinkedHashMap<>();
        List<String> warnings = new ArrayList<>();

        if (customProfile != null && customProfile.rules() != null && !customProfile.rules().isEmpty()) {
            for (MappingRule rule : customProfile.rules()) {
                Object val = source.get(rule.sourceField());
                if ((val == null || String.valueOf(val).isBlank()) && rule.defaultValue() != null) {
                    val = rule.defaultValue();
                }
                if (val == null || String.valueOf(val).isBlank()) {
                    if (rule.required()) {
                        warnings.add("Required mapped source field missing: " + rule.sourceField());
                    }
                    continue;
                }
                mapped.put(rule.targetField(), applyTransform(rule.transformType(), String.valueOf(val)));
            }
        }

        // Apply canonical Dublin Core fallback for any standard field not already set
        mapped.putIfAbsent("title", firstNonBlank(source.get("title"), "Untitled External Record (" + item.externalIdentifier() + ")"));
        if (source.get("description") != null) mapped.putIfAbsent("description", source.get("description"));
        if (source.get("creator") != null) mapped.putIfAbsent("creator", source.get("creator"));
        if (source.get("subject") != null) mapped.putIfAbsent("tags", source.get("subject"));
        if (source.get("type") != null) mapped.putIfAbsent("category", source.get("type"));
        mapped.putIfAbsent("externalIdentifier", item.externalIdentifier());

        String rawLang = stringOrNull(mapped.getOrDefault("language", source.get("language")));
        String normalizedLang = normalizeLanguage(rawLang, defaultLanguage, warnings);
        mapped.put("language", normalizedLang);

        String rawDate = stringOrNull(mapped.getOrDefault("historicalDateExpression", source.get("date")));
        if (rawDate != null && !rawDate.isBlank()) {
            mapped.put("historicalDateExpression", rawDate);
            mapped.put("datePrecision", inferDatePrecision(rawDate));
        } else {
            mapped.put("datePrecision", "UNKNOWN");
        }

        String rights = stringOrNull(source.getOrDefault("rights", item.rightsStatement()));
        if (rights == null || rights.isBlank()) {
            warnings.add("No explicit rights or license declaration found in external metadata; human review required.");
        } else {
            mapped.put("rightsStatement", rights);
        }
        if (item.attribution() != null) {
            mapped.put("attribution", item.attribution());
        }
        if (source.get("title") == null || String.valueOf(source.get("title")).isBlank()) {
            warnings.add("Source metadata lacked a title; placeholder title generated.");
        }

        return new MappingResult(mapped, unknown, warnings);
    }

    private String normalizeLanguage(String rawLang, String defaultLang, List<String> warnings) {
        if (rawLang == null || rawLang.isBlank()) {
            return defaultLang != null && !defaultLang.isBlank() ? defaultLang : "en";
        }
        String key = rawLang.trim().toLowerCase(Locale.ROOT);
        String resolved = LANGUAGE_ALIASES.get(key);
        if (resolved != null) return resolved;
        if (key.length() <= 5 && key.matches("[a-z]{2,3}(-[a-z0-9]{2,4})?")) {
            return key;
        }
        warnings.add("Unrecognized language value '" + rawLang + "'; preserved raw field and defaulted primary language.");
        return defaultLang != null && !defaultLang.isBlank() ? defaultLang : "en";
    }

    private String inferDatePrecision(String rawDate) {
        String trimmed = rawDate.trim().toLowerCase(Locale.ROOT);
        if (EXACT_YEAR_OR_ISO.matcher(trimmed).matches()) return "EXACT";
        if (YEAR_RANGE.matcher(trimmed).matches()) return "RANGE";
        if (trimmed.contains("circa") || trimmed.contains("c.") || trimmed.contains("approx") || trimmed.contains("around")) {
            return "APPROXIMATE";
        }
        if (trimmed.contains("century")) return "CENTURY";
        return "UNKNOWN";
    }

    private String applyTransform(String transformType, String value) {
        if (transformType == null) return value.trim();
        return switch (transformType.toUpperCase(Locale.ROOT)) {
            case "LOWERCASE" -> value.trim().toLowerCase(Locale.ROOT);
            case "UPPERCASE" -> value.trim().toUpperCase(Locale.ROOT);
            default -> value.trim();
        };
    }

    private String firstNonBlank(Object val, String fallback) {
        if (val != null && !String.valueOf(val).isBlank()) return String.valueOf(val).trim();
        return fallback;
    }

    private String stringOrNull(Object val) {
        return val != null ? String.valueOf(val) : null;
    }

    public record MappingResult(
        Map<String, Object> normalizedMetadata,
        Map<String, Object> unknownFields,
        List<String> validationWarnings
    ) {}
}
