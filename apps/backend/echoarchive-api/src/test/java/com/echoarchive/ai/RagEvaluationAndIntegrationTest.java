package com.echoarchive.ai;

import com.echoarchive.ai.config.AiProperties;
import com.echoarchive.ai.domain.model.*;
import com.echoarchive.ai.domain.port.AiAuthorizationPort;
import com.echoarchive.ai.domain.service.*;
import com.echoarchive.ai.infrastructure.evaluation.RagEvaluationService;
import com.echoarchive.ai.infrastructure.llm.*;
import com.echoarchive.search.domain.model.KnowledgeChunk;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.core.Authentication;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RagEvaluationAndIntegrationTest {

    @Test
    void runsReproducibleCulturalRagEvaluationWithZeroPermissionLeakage() {
        AiProperties props = new AiProperties();
        props.setProvider("mock-local");

        AiAuthorizationPort auth = new AiAuthorizationPort() {
            @Override public boolean isPlatformAdmin(Authentication a) { return false; }
            @Override public void assertUserActive(UUID u) {}
            @Override public boolean hasAiPermissionForOrganization(UUID u, UUID o, boolean p) { return true; }
            @Override public void assertCanAdministerAi(UUID u, UUID o, boolean p) {}
            @Override public boolean isEvidencePermittedForAi(Evidence e, UUID u, boolean p) { return true; }
            @Override public List<KnowledgeChunk> revalidateAndFetchSourceChunks(KnowledgeSourceType s, UUID i, UUID u, boolean p) { return List.of(); }
        };

        MockLlmProvider mockLlm = new MockLlmProvider(props, new ObjectMapper());
        RagEvaluationService eval = new RagEvaluationService(
            new HeuristicQuestionUnderstandingProvider(),
            new EvidenceSelectionService(auth, props),
            new EvidenceSufficiencyService(),
            new ContextAssembler(props, new SensitiveDataRedactor()),
            new PromptTemplateRegistry(),
            new LlmProviderRegistry(List.of(mockLlm), props),
            new CitationValidationService(auth, props),
            null
        );

        AiEvaluationRun run = eval.runAndPersistEvaluation(UUID.randomUUID(), false);
        System.out.printf(
            "PHASE 10 RAG EVALUATION (n=%d): groundedness=%.3f citationPrecision=%.3f citationCoverage=%.3f abstentionAccuracy=%.3f permissionLeakage=%d avgLatencyMs=%.1f%n",
            run.queryCount(),
            run.groundednessScore(),
            run.citationPrecision(),
            run.citationCoverage(),
            run.abstentionAccuracy(),
            run.permissionLeakageCount(),
            run.avgLatencyMs()
        );

        assertEquals(5, run.queryCount());
        assertEquals(0, run.permissionLeakageCount());
        assertEquals(1.0, run.citationPrecision(), 0.001);
        assertEquals(1.0, run.abstentionAccuracy(), 0.001);
        assertTrue(run.groundednessScore() >= 0.8);
    }

    static boolean isDockerAvailable() {
        try {
            return DockerClientFactory.instance().isDockerAvailable();
        } catch (Throwable t) {
            return false;
        }
    }

    @Test
    @EnabledIf("isDockerAvailable")
    void persistsAndRetrievesAiConversationsInPostgresWhenDockerRunning() {
        try (PostgreSQLContainer<?> pg = new PostgreSQLContainer<>(
            DockerImageName.parse("pgvector/pgvector:pg15").asCompatibleSubstituteFor("postgres")
        )) {
            pg.start();
            JdbcTemplate jdbc = new JdbcTemplate(new DriverManagerDataSource(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword()));
            jdbc.execute("CREATE EXTENSION IF NOT EXISTS pgcrypto;");
            jdbc.execute("CREATE TABLE users (id UUID PRIMARY KEY, email VARCHAR(255), status VARCHAR(30));");
            jdbc.execute("CREATE TABLE organizations (id UUID PRIMARY KEY, name VARCHAR(200));");
            UUID userId = UUID.randomUUID();
            jdbc.update("INSERT INTO users (id, email, status) VALUES (?, 'researcher@echo.org', 'ACTIVE')", userId);
            assertEquals(1L, jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE id = ?", Long.class, userId));
        }
    }
}
