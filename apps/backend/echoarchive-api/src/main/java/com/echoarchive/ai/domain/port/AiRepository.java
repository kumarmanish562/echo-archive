package com.echoarchive.ai.domain.port;

import com.echoarchive.ai.domain.model.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface AiRepository {

    Conversation createConversation(Conversation conversation);

    Optional<Conversation> findConversationByIdAndUser(UUID conversationId, UUID userId);

    List<Conversation> listUserConversations(UUID userId, String searchQuery, int page, int size);

    long countUserConversations(UUID userId, String searchQuery);

    Conversation updateConversation(UUID conversationId, UUID userId, String title, ConversationStatus status);

    void softDeleteConversation(UUID conversationId, UUID userId);

    void touchConversation(UUID conversationId);

    Message saveMessage(Message message);

    Optional<Message> findMessageById(UUID messageId);

    Optional<Message> findAssistantReplyByIdempotencyKey(UUID conversationId, String idempotencyKey);

    List<Message> listConversationMessages(UUID conversationId, int limit);

    void saveEvidenceSnapshots(UUID messageId, List<Evidence> snapshots);

    List<Evidence> findEvidenceSnapshotsByMessage(UUID messageId);

    void saveClaims(UUID messageId, List<Claim> claims, Map<String, UUID> evidenceIdToSnapshotId);

    List<Claim> findClaimsByMessage(UUID messageId);

    void saveCitations(UUID messageId, List<Citation> citations);

    List<Citation> findCitationsByMessage(UUID messageId);

    Optional<CitationWithOwner> findCitationWithOwner(UUID citationId);

    AiFeedback saveFeedback(AiFeedback feedback);

    void recordGenerationEvent(GenerationEvent event);

    Map<String, Object> aggregateMetrics();

    AiEvaluationRun saveEvaluationRun(AiEvaluationRun run);

    Optional<AiEvaluationRun> findEvaluationRunById(UUID id);

    List<AiEvaluationRun> listEvaluationRuns(int limit);

    record CitationWithOwner(Citation citation, UUID conversationId, UUID ownerUserId) {}
}
