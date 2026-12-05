package com.echoarchive.ai.infrastructure.persistence;

import com.echoarchive.ai.domain.model.*;
import com.echoarchive.ai.domain.port.AiRepository;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.model.ProvenanceSummary;
import com.echoarchive.search.domain.model.SourceReference;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.*;

@Repository
public class JdbcAiRepository implements AiRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcAiRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public Conversation createConversation(Conversation conversation) {
        jdbcTemplate.update(
            """
            INSERT INTO ai_conversations (id, user_id, organization_id, title, status, preferred_language, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, NOW(), NOW())
            """,
            conversation.id(),
            conversation.userId(),
            conversation.organizationId(),
            conversation.title(),
            conversation.status().name(),
            conversation.preferredLanguage()
        );
        return findConversationByIdAndUser(conversation.id(), conversation.userId()).orElse(conversation);
    }

    @Override
    public Optional<Conversation> findConversationByIdAndUser(UUID conversationId, UUID userId) {
        List<Conversation> list = jdbcTemplate.query(
            """
            SELECT * FROM ai_conversations
            WHERE id = ? AND user_id = ? AND status <> 'DELETED'
            """,
            conversationRowMapper(),
            conversationId,
            userId
        );
        return list.stream().findFirst();
    }

    @Override
    public List<Conversation> listUserConversations(UUID userId, String searchQuery, int page, int size) {
        if (searchQuery != null && !searchQuery.isBlank()) {
            String like = "%" + searchQuery.trim() + "%";
            return jdbcTemplate.query(
                """
                SELECT * FROM ai_conversations
                WHERE user_id = ? AND status <> 'DELETED' AND LOWER(title) LIKE LOWER(?)
                ORDER BY updated_at DESC
                LIMIT ? OFFSET ?
                """,
                conversationRowMapper(),
                userId, like, size, page * size
            );
        }
        return jdbcTemplate.query(
            """
            SELECT * FROM ai_conversations
            WHERE user_id = ? AND status <> 'DELETED'
            ORDER BY updated_at DESC
            LIMIT ? OFFSET ?
            """,
            conversationRowMapper(),
            userId, size, page * size
        );
    }

    @Override
    public long countUserConversations(UUID userId, String searchQuery) {
        if (searchQuery != null && !searchQuery.isBlank()) {
            String like = "%" + searchQuery.trim() + "%";
            Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ai_conversations WHERE user_id = ? AND status <> 'DELETED' AND LOWER(title) LIKE LOWER(?)",
                Long.class,
                userId, like
            );
            return count != null ? count : 0L;
        }
        Long count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM ai_conversations WHERE user_id = ? AND status <> 'DELETED'",
            Long.class,
            userId
        );
        return count != null ? count : 0L;
    }

    @Override
    public Conversation updateConversation(UUID conversationId, UUID userId, String title, ConversationStatus status) {
        jdbcTemplate.update(
            """
            UPDATE ai_conversations
            SET title = ?, status = ?, updated_at = NOW()
            WHERE id = ? AND user_id = ?
            """,
            title, status.name(), conversationId, userId
        );
        return findConversationByIdAndUser(conversationId, userId)
            .orElseThrow(() -> new AiResourceNotFoundException("Conversation not found: " + conversationId));
    }

    @Override
    public void softDeleteConversation(UUID conversationId, UUID userId) {
        jdbcTemplate.update(
            "UPDATE ai_conversations SET status = 'DELETED', updated_at = NOW() WHERE id = ? AND user_id = ?",
            conversationId, userId
        );
    }

    @Override
    public void touchConversation(UUID conversationId) {
        jdbcTemplate.update("UPDATE ai_conversations SET updated_at = NOW() WHERE id = ?", conversationId);
    }

    @Override
    public Message saveMessage(Message msg) {
        jdbcTemplate.update(
            """
            INSERT INTO ai_messages (
                id, conversation_id, parent_message_id, role, content, language_code,
                answer_status, model_provider, model_name, prompt_version, token_usage,
                idempotency_key, limitations, follow_up_suggestions, is_translated_answer,
                correlation_id, created_at
            ) VALUES (
                ?, ?, ?, ?, ?, ?,
                ?, ?, ?, ?, CAST(? AS jsonb),
                ?, CAST(? AS jsonb), CAST(? AS jsonb), ?,
                ?, NOW()
            )
            """,
            msg.id(),
            msg.conversationId(),
            msg.parentMessageId(),
            msg.role().name(),
            msg.content(),
            msg.languageCode(),
            msg.answerStatus() != null ? msg.answerStatus().name() : null,
            msg.modelProvider(),
            msg.modelName(),
            msg.promptVersion(),
            toJson(msg.tokenUsage() == null ? Map.of() : msg.tokenUsage()),
            msg.idempotencyKey(),
            toJson(msg.limitations() == null ? List.of() : msg.limitations()),
            toJson(msg.followUpSuggestions() == null ? List.of() : msg.followUpSuggestions()),
            msg.translatedAnswer(),
            msg.correlationId()
        );
        return findMessageById(msg.id()).orElse(msg);
    }

    @Override
    public Optional<Message> findMessageById(UUID messageId) {
        List<Message> list = jdbcTemplate.query(
            "SELECT * FROM ai_messages WHERE id = ?",
            messageRowMapper(),
            messageId
        );
        return list.stream().findFirst();
    }

    @Override
    public Optional<Message> findAssistantReplyByIdempotencyKey(UUID conversationId, String idempotencyKey) {
        List<Message> list = jdbcTemplate.query(
            """
            SELECT a.* FROM ai_messages a
            JOIN ai_messages u ON u.id = a.parent_message_id
            WHERE a.conversation_id = ?
              AND u.conversation_id = ?
              AND u.role = 'USER'
              AND u.idempotency_key = ?
              AND a.role = 'ASSISTANT'
            ORDER BY a.created_at DESC
            LIMIT 1
            """,
            messageRowMapper(),
            conversationId, conversationId, idempotencyKey
        );
        return list.stream().findFirst();
    }

    @Override
    public List<Message> listConversationMessages(UUID conversationId, int limit) {
        return jdbcTemplate.query(
            """
            SELECT * FROM ai_messages
            WHERE conversation_id = ?
            ORDER BY created_at ASC
            LIMIT ?
            """,
            messageRowMapper(),
            conversationId, Math.max(1, limit)
        );
    }

    @Override
    public void saveEvidenceSnapshots(UUID messageId, List<Evidence> snapshots) {
        for (Evidence ev : snapshots) {
            jdbcTemplate.update(
                """
                INSERT INTO ai_evidence_snapshots (
                    id, message_id, knowledge_document_id, knowledge_chunk_id, archive_record_id,
                    organization_id, source_type, source_id, source_version, language_code,
                    title, source_reference, provenance_summary, evidence_hash,
                    retrieval_rank, retrieval_score, is_translated_source, created_at
                ) VALUES (
                    ?, ?, ?, ?, ?,
                    ?, ?, ?, ?, ?,
                    ?, CAST(? AS jsonb), CAST(? AS jsonb), ?,
                    ?, ?, ?, NOW()
                )
                ON CONFLICT (message_id, knowledge_chunk_id) DO NOTHING
                """,
                ev.snapshotId(),
                messageId,
                ev.knowledgeDocumentId(),
                ev.chunkId(),
                ev.recordId(),
                ev.organizationId(),
                ev.sourceType().name(),
                ev.sourceId(),
                ev.sourceVersion(),
                ev.languageCode(),
                ev.title(),
                toJson(ev.sourceReference()),
                toJson(ev.provenanceSummary() != null ? ev.provenanceSummary() : ProvenanceSummary.empty()),
                ev.evidenceHash(),
                ev.retrievalRank(),
                ev.retrievalScore(),
                ev.translatedSource()
            );
        }
    }

    @Override
    public List<Evidence> findEvidenceSnapshotsByMessage(UUID messageId) {
        return jdbcTemplate.query(
            """
            SELECT * FROM ai_evidence_snapshots
            WHERE message_id = ?
            ORDER BY retrieval_rank ASC
            """,
            (rs, rn) -> {
                SourceReference ref = fromJson(rs.getString("source_reference"), SourceReference.class, null);
                ProvenanceSummary prov = fromJson(rs.getString("provenance_summary"), ProvenanceSummary.class, ProvenanceSummary.empty());
                return new Evidence(
                    "evidence-" + rs.getInt("retrieval_rank"),
                    rs.getObject("id", UUID.class),
                    rs.getObject("knowledge_document_id", UUID.class),
                    rs.getObject("archive_record_id", UUID.class),
                    rs.getObject("knowledge_chunk_id", UUID.class),
                    rs.getObject("organization_id", UUID.class),
                    ref != null ? ref.collectionId() : null,
                    KnowledgeSourceType.valueOf(rs.getString("source_type")),
                    rs.getObject("source_id", UUID.class),
                    rs.getInt("source_version"),
                    rs.getString("language_code"),
                    rs.getString("title"),
                    "",
                    ref,
                    prov.verificationStatus(),
                    "PUBLISHED",
                    rs.getDouble("retrieval_score"),
                    rs.getInt("retrieval_rank"),
                    rs.getString("evidence_hash"),
                    rs.getBoolean("is_translated_source"),
                    prov
                );
            },
            messageId
        );
    }

    @Override
    public void saveClaims(UUID messageId, List<Claim> claims, Map<String, UUID> evidenceIdToSnapshotId) {
        for (Claim claim : claims) {
            jdbcTemplate.update(
                """
                INSERT INTO ai_claims (id, message_id, claim_key, claim_text, grounding_status, confidence, created_at)
                VALUES (?, ?, ?, ?, ?, ?, NOW())
                """,
                claim.id(), messageId, claim.claimKey(), claim.text(), claim.groundingStatus().name(), claim.confidence()
            );
            for (String evId : claim.evidenceIds()) {
                UUID snapId = evidenceIdToSnapshotId.get(evId);
                if (snapId != null) {
                    String rel = claim.evidenceRelationships() != null
                        ? claim.evidenceRelationships().getOrDefault(evId, "SUPPORTS")
                        : "SUPPORTS";
                    jdbcTemplate.update(
                        """
                        INSERT INTO ai_claim_evidence (id, claim_id, evidence_snapshot_id, relationship, created_at)
                        VALUES (?, ?, ?, ?, NOW())
                        ON CONFLICT (claim_id, evidence_snapshot_id) DO NOTHING
                        """,
                        UUID.randomUUID(), claim.id(), snapId, rel
                    );
                }
            }
        }
    }

    @Override
    public List<Claim> findClaimsByMessage(UUID messageId) {
        List<Claim> baseClaims = jdbcTemplate.query(
            "SELECT * FROM ai_claims WHERE message_id = ? ORDER BY created_at ASC",
            (rs, rn) -> new Claim(
                rs.getObject("id", UUID.class),
                rs.getString("claim_key"),
                rs.getString("claim_text"),
                Claim.GroundingStatus.valueOf(rs.getString("grounding_status")),
                List.of(),
                List.of(),
                rs.getObject("confidence") != null ? rs.getDouble("confidence") : null,
                Map.of()
            ),
            messageId
        );
        List<Claim> enriched = new ArrayList<>();
        for (Claim c : baseClaims) {
            List<Map<String, Object>> links = jdbcTemplate.queryForList(
                """
                SELECT aes.retrieval_rank, ce.relationship, cit.citation_key
                FROM ai_claim_evidence ce
                JOIN ai_evidence_snapshots aes ON aes.id = ce.evidence_snapshot_id
                LEFT JOIN ai_citations cit ON cit.evidence_snapshot_id = aes.id AND cit.message_id = aes.message_id
                WHERE ce.claim_id = ?
                ORDER BY aes.retrieval_rank ASC
                """,
                c.id()
            );
            List<String> evIds = new ArrayList<>();
            List<String> citIds = new ArrayList<>();
            Map<String, String> rels = new LinkedHashMap<>();
            for (Map<String, Object> row : links) {
                String evKey = "evidence-" + row.get("retrieval_rank");
                evIds.add(evKey);
                rels.put(evKey, String.valueOf(row.get("relationship")));
                if (row.get("citation_key") != null) {
                    citIds.add(String.valueOf(row.get("citation_key")));
                }
            }
            enriched.add(new Claim(c.id(), c.claimKey(), c.text(), c.groundingStatus(), evIds, citIds, c.confidence(), rels));
        }
        return enriched;
    }

    @Override
    public void saveCitations(UUID messageId, List<Citation> citations) {
        for (Citation cit : citations) {
            jdbcTemplate.update(
                """
                INSERT INTO ai_citations (
                    id, message_id, evidence_snapshot_id, citation_key, archive_record_id,
                    knowledge_chunk_id, source_type, source_id, source_version,
                    title, language_code, source_reference, created_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb), NOW())
                """,
                cit.id(), messageId, cit.evidenceSnapshotId(), cit.citationKey(), cit.recordId(),
                cit.chunkId(), cit.sourceType().name(), cit.sourceId(), cit.sourceVersion(),
                cit.title(), cit.languageCode(), toJson(cit.sourceReference())
            );
        }
    }

    @Override
    public List<Citation> findCitationsByMessage(UUID messageId) {
        return jdbcTemplate.query(
            """
            SELECT c.*, aes.retrieval_rank, aes.is_translated_source
            FROM ai_citations c
            JOIN ai_evidence_snapshots aes ON aes.id = c.evidence_snapshot_id
            WHERE c.message_id = ?
            ORDER BY aes.retrieval_rank ASC
            """,
            citationRowMapper(),
            messageId
        );
    }

    @Override
    public Optional<CitationWithOwner> findCitationWithOwner(UUID citationId) {
        List<CitationWithOwner> rows = jdbcTemplate.query(
            """
            SELECT c.*, aes.retrieval_rank, aes.is_translated_source, conv.id AS conv_id, conv.user_id AS owner_user_id
            FROM ai_citations c
            JOIN ai_evidence_snapshots aes ON aes.id = c.evidence_snapshot_id
            JOIN ai_messages msg ON msg.id = c.message_id
            JOIN ai_conversations conv ON conv.id = msg.conversation_id
            WHERE c.id = ? AND conv.status <> 'DELETED'
            """,
            (rs, rn) -> new CitationWithOwner(
                mapCitation(rs),
                rs.getObject("conv_id", UUID.class),
                rs.getObject("owner_user_id", UUID.class)
            ),
            citationId
        );
        return rows.stream().findFirst();
    }

    @Override
    public AiFeedback saveFeedback(AiFeedback fb) {
        jdbcTemplate.update(
            """
            INSERT INTO ai_feedback (id, message_id, user_id, rating, reason, comment, created_at)
            VALUES (?, ?, ?, ?, ?, ?, NOW())
            ON CONFLICT (message_id, user_id) DO UPDATE SET
                rating = EXCLUDED.rating,
                reason = EXCLUDED.reason,
                comment = EXCLUDED.comment,
                created_at = NOW()
            """,
            fb.id(), fb.messageId(), fb.userId(), fb.rating().name(), fb.reason(), fb.comment()
        );
        return fb;
    }

    @Override
    public void recordGenerationEvent(GenerationEvent e) {
        jdbcTemplate.update(
            """
            INSERT INTO ai_generation_events (
                id, conversation_id, message_id, user_id, organization_id,
                provider, model_name, prompt_version, retrieval_duration_ms,
                generation_duration_ms, validation_duration_ms, input_tokens,
                output_tokens, evidence_count, status, error_code, correlation_id, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())
            """,
            e.id(), e.conversationId(), e.messageId(), e.userId(), e.organizationId(),
            e.provider(), e.modelName(), e.promptVersion(), e.retrievalDurationMs(),
            e.generationDurationMs(), e.validationDurationMs(), e.inputTokens(),
            e.outputTokens(), e.evidenceCount(), e.status(), e.errorCode(), e.correlationId()
        );
    }

    @Override
    public Map<String, Object> aggregateMetrics() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            """
            SELECT
                COUNT(*) AS totalRequests,
                COALESCE(SUM(CASE WHEN status = 'FAILED' THEN 1 ELSE 0 END), 0) AS failedRequests,
                COALESCE(SUM(CASE WHEN status = 'INSUFFICIENT_EVIDENCE' THEN 1 ELSE 0 END), 0) AS insufficientEvidenceCount,
                COALESCE(AVG(retrieval_duration_ms), 0) AS avgRetrievalDurationMs,
                COALESCE(AVG(generation_duration_ms), 0) AS avgGenerationDurationMs,
                COALESCE(AVG(validation_duration_ms), 0) AS avgValidationDurationMs,
                COALESCE(AVG(evidence_count), 0) AS avgEvidenceCount,
                COALESCE(SUM(input_tokens), 0) AS totalInputTokens,
                COALESCE(SUM(output_tokens), 0) AS totalOutputTokens
            FROM ai_generation_events
            """
        );
        return rows.isEmpty() ? Map.of() : rows.get(0);
    }

    @Override
    public AiEvaluationRun saveEvaluationRun(AiEvaluationRun run) {
        jdbcTemplate.update(
            """
            INSERT INTO ai_evaluations (
                id, dataset_version, provider, model_name, query_count,
                groundedness_score, citation_precision, citation_coverage,
                abstention_accuracy, permission_leakage_count, avg_latency_ms,
                details, evaluated_by, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?, NOW())
            """,
            run.id(), run.datasetVersion(), run.provider(), run.modelName(), run.queryCount(),
            run.groundednessScore(), run.citationPrecision(), run.citationCoverage(),
            run.abstentionAccuracy(), run.permissionLeakageCount(), run.avgLatencyMs(),
            toJson(run.details() == null ? Map.of() : run.details()), run.evaluatedBy()
        );
        return run;
    }

    @Override
    public Optional<AiEvaluationRun> findEvaluationRunById(UUID id) {
        List<AiEvaluationRun> list = jdbcTemplate.query(
            "SELECT * FROM ai_evaluations WHERE id = ?",
            evalRowMapper(),
            id
        );
        return list.stream().findFirst();
    }

    @Override
    public List<AiEvaluationRun> listEvaluationRuns(int limit) {
        return jdbcTemplate.query(
            "SELECT * FROM ai_evaluations ORDER BY created_at DESC LIMIT ?",
            evalRowMapper(),
            Math.max(1, limit)
        );
    }

    private RowMapper<Conversation> conversationRowMapper() {
        return (rs, rn) -> new Conversation(
            rs.getObject("id", UUID.class),
            rs.getObject("user_id", UUID.class),
            rs.getObject("organization_id", UUID.class),
            rs.getString("title"),
            ConversationStatus.valueOf(rs.getString("status")),
            rs.getString("preferred_language"),
            toInstant(rs, "created_at"),
            toInstant(rs, "updated_at")
        );
    }

    private RowMapper<Message> messageRowMapper() {
        return (rs, rn) -> {
            String statusStr = rs.getString("answer_status");
            return new Message(
                rs.getObject("id", UUID.class),
                rs.getObject("conversation_id", UUID.class),
                rs.getObject("parent_message_id", UUID.class),
                MessageRole.valueOf(rs.getString("role")),
                rs.getString("content"),
                rs.getString("language_code"),
                statusStr == null ? null : AnswerStatus.valueOf(statusStr),
                rs.getString("model_provider"),
                rs.getString("model_name"),
                rs.getString("prompt_version"),
                fromJsonMap(rs.getString("token_usage")),
                rs.getString("idempotency_key"),
                fromJsonList(rs.getString("limitations")),
                fromJsonList(rs.getString("follow_up_suggestions")),
                rs.getBoolean("is_translated_answer"),
                rs.getString("correlation_id"),
                toInstant(rs, "created_at")
            );
        };
    }

    private RowMapper<Citation> citationRowMapper() {
        return (rs, rn) -> mapCitation(rs);
    }

    private Citation mapCitation(ResultSet rs) throws SQLException {
        return new Citation(
            rs.getObject("id", UUID.class),
            rs.getString("citation_key"),
            "evidence-" + rs.getInt("retrieval_rank"),
            rs.getObject("evidence_snapshot_id", UUID.class),
            rs.getObject("archive_record_id", UUID.class),
            rs.getObject("knowledge_chunk_id", UUID.class),
            KnowledgeSourceType.valueOf(rs.getString("source_type")),
            rs.getObject("source_id", UUID.class),
            rs.getInt("source_version"),
            rs.getString("title"),
            rs.getString("language_code"),
            fromJson(rs.getString("source_reference"), SourceReference.class, null),
            rs.getBoolean("is_translated_source")
        );
    }

    private RowMapper<AiEvaluationRun> evalRowMapper() {
        return (rs, rn) -> new AiEvaluationRun(
            rs.getObject("id", UUID.class),
            rs.getString("dataset_version"),
            rs.getString("provider"),
            rs.getString("model_name"),
            rs.getInt("query_count"),
            rs.getDouble("groundedness_score"),
            rs.getDouble("citation_precision"),
            rs.getDouble("citation_coverage"),
            rs.getDouble("abstention_accuracy"),
            rs.getInt("permission_leakage_count"),
            rs.getDouble("avg_latency_ms"),
            fromJsonMap(rs.getString("details")),
            rs.getObject("evaluated_by", UUID.class),
            toInstant(rs, "created_at")
        );
    }

    private Instant toInstant(ResultSet rs, String col) throws SQLException {
        var ts = rs.getTimestamp(col);
        return ts == null ? null : ts.toInstant();
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }

    private <T> T fromJson(String raw, Class<T> type, T fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return objectMapper.readValue(raw, type);
        } catch (Exception e) {
            return fallback;
        }
    }

    private Map<String, Object> fromJsonMap(String raw) {
        if (raw == null || raw.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    private List<String> fromJsonList(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
