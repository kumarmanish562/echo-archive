package com.echoarchive.ai.domain.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads and caches version-controlled prompt templates from classpath resources.
 */
@Service
public class PromptTemplateRegistry {

    private final Map<String, String> cache = new ConcurrentHashMap<>();

    public String getTemplate(String version) {
        String safeVersion = (version == null || version.isBlank()) ? "answer-generation-v1" : version.trim();
        if (!safeVersion.matches("[a-z0-9-]+")) {
            throw new IllegalArgumentException("Invalid prompt version format: " + safeVersion);
        }
        return cache.computeIfAbsent(safeVersion, this::loadFromClasspath);
    }

    public String renderAnswerSystemPrompt(String version, String responseLanguage) {
        String tpl = getTemplate(version);
        return tpl.replace("{{responseLanguage}}", responseLanguage == null ? "en" : responseLanguage);
    }

    private String loadFromClasspath(String version) {
        String path = "ai/prompts/" + version + ".txt";
        ClassPathResource resource = new ClassPathResource(path);
        if (!resource.exists()) {
            throw new IllegalArgumentException("Prompt template not found: " + path);
        }
        try (var in = resource.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed loading prompt template " + path, ex);
        }
    }
}
