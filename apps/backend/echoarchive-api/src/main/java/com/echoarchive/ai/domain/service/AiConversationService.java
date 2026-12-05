package com.echoarchive.ai.domain.service;

import com.echoarchive.ai.config.AiProperties;
import com.echoarchive.ai.domain.model.*;
import com.echoarchive.ai.domain.port.AiAuthorizationPort;
import com.echoarchive.ai.domain.port.AiRepository;
import com.echoarchive.ai.domain.port.AiRepository.CitationWithOwner;
import com.echoarchive.search.domain.model.KnowledgeChunk;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

@Service
public class AiConversationService {

    private final AiRepository repository;
    private final AiAuthorizationPort authorizationPort;
    private final AiProperties properties;

    public AiConversationService(
        AiRepository repository,
        AiAuthorizationPort authorizationPort,
        AiProperties properties
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.properties = properties;
    }

    public Conversation createConversation(UUID userId, UUID organizationId, String title, String preferredLanguage, boolean platformAdmin) {
        authorizationPort.assertUserActive(userId);
        if (organizationId != null && !authorizationPort.hasAiPermissionForOrganization(userId, organizationId, platformAdmin)) {
            throw new AccessDeniedException("User is not authorized for AI discovery in organization " + organizationId);
        }
        String safeTitle = (title == null || title.isBlank()) ? "Cultural Discovery Research" : title.trim();
        if (safeTitle.length() > 200) {
            safeTitle = safeTitle.substring(0, 200);
        }
        String safeLang = normalizeLanguage(preferredLanguage);
        Instant now = Instant.now();
        return repository.createConversation(new Conversation(
            UUID.randomUUID(),
            userId,
            organizationId,
            safeTitle,
            ConversationStatus.ACTIVE,
            safeLang,
            now,
            now
        ));
    }

    public Conversation getOwnedConversation(UUID conversationId, UUID userId) {
        authorizationPort.assertUserActive(userId);
        return repository.findConversationByIdAndUser(conversationId, userId)
            .filter(c -> c.status() != ConversationStatus.DELETED)
            .orElseThrow(() -> new AiResourceNotFoundException("Conversation not found: " + conversationId));
    }

    public PagedConversations listConversations(UUID userId, String query, int page, int size) {
        authorizationPort.assertUserActive(userId);
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 50));
        List<Conversation> items = repository.listUserConversations(userId, query, safePage, safeSize);
        long total = repository.countUserConversations(userId, query);
        return new PagedConversations(items, safePage, safeSize, total);
    }

    public Conversation renameConversation(UUID conversationId, UUID userId, String newTitle, ConversationStatus newStatus) {
        Conversation existing = getOwnedConversation(conversationId, userId);
        String title = (newTitle == null || newTitle.isBlank()) ? existing.title() : newTitle.trim();
        if (title.length() > 200) {
            title = title.substring(0, 200);
        }
        ConversationStatus status = newStatus == null ? existing.status() : newStatus;
        return repository.updateConversation(conversationId, userId, title, status);
    }

    public void deleteConversation(UUID conversationId, UUID userId) {
        getOwnedConversation(conversationId, userId);
        repository.softDeleteConversation(conversationId, userId);
    }

    public List<Message> getMessages(UUID conversationId, UUID userId) {
        getOwnedConversation(conversationId, userId);
        return repository.listConversationMessages(conversationId, 100);
    }

    public AiAnswer getMessageAnswerDetail(UUID messageId, UUID userId) {
        authorizationPort.assertUserActive(userId);
        Message message = repository.findMessageById(messageId)
            .orElseThrow(() -> new AiResourceNotFoundException("Message not found: " + messageId));
        getOwnedConversation(message.conversationId(), userId);

        List<Evidence> evidence = repository.findEvidenceSnapshotsByMessage(messageId);
        List<Claim> claims = repository.findClaimsByMessage(messageId);
        List<Citation> citations = repository.findCitationsByMessage(messageId);

        return new AiAnswer(
            message.id(),
            message.conversationId(),
            message.parentMessageId(),
            message.role(),
            message.content(),
            message.languageCode(),
            message.answerStatus(),
            message.translatedAnswer(),
            claims,
            citations,
            evidence,
            message.limitations(),
            message.followUpSuggestions(),
            message.modelProvider(),
            message.modelName(),
            message.promptVersion(),
            message.tokenUsage(),
            null,
            message.correlationId(),
            message.createdAt()
        );
    }

    public List<Citation> getMessageCitations(UUID messageId, UUID userId, boolean platformAdmin) {
        AiAnswer detail = getMessageAnswerDetail(messageId, userId);
        // Re-verify live source permissions for each citation before returning
        return detail.citations().stream()
            .filter(cit -> {
                Evidence dummy = new Evidence(
                    cit.evidenceId(), cit.evidenceSnapshotId(), null, cit.recordId(), cit.chunkId(),
                    null, null, cit.sourceType(), cit.sourceId(), cit.sourceVersion(),
                    cit.languageCode(), cit.title(), "", cit.sourceReference(), null, "PUBLISHED",
                    0.0, 1, "", cit.translatedSource(), null
                );
                return authorizationPort.isEvidencePermittedForAi(dummy, userId, platformAdmin);
            })
            .toList();
    }

    public AuthorizedCitationSource resolveAuthorizedCitationSource(UUID citationId, UUID userId, boolean platformAdmin) {
        authorizationPort.assertUserActive(userId);
        CitationWithOwner cwo = repository.findCitationWithOwner(citationId)
            .orElseThrow(() -> new AiResourceNotFoundException("Citation not found: " + citationId));
        if (!userId.equals(cwo.ownerUserId())) {
            throw new AccessDeniedException("User does not own the conversation containing citation " + citationId);
        }
        Citation citation = cwo.citation();
        List<KnowledgeChunk> chunks = authorizationPort.revalidateAndFetchSourceChunks(
            citation.sourceType(), citation.sourceId(), userId, platformAdmin
        );
        return new AuthorizedCitationSource(citation, chunks);
    }

    public AiFeedback submitFeedback(UUID messageId, UUID userId, AiFeedback.Rating rating, String reason, String comment) {
        authorizationPort.assertUserActive(userId);
        Message message = repository.findMessageById(messageId)
            .orElseThrow(() -> new AiResourceNotFoundException("Message not found: " + messageId));
        getOwnedConversation(message.conversationId(), userId);
        if (message.role() != MessageRole.ASSISTANT) {
            throw new IllegalArgumentException("Feedback can only be attached to assistant messages");
        }
        return repository.saveFeedback(new AiFeedback(
            UUID.randomUUID(),
            messageId,
            userId,
            rating,
            reason,
            comment,
            Instant.now()
        ));
    }

    private String normalizeLanguage(String lang) {
        if (lang == null || lang.isBlank()) {
            return "en";
        }
        String clean = lang.trim().toLowerCase(Locale.ROOT);
        if (!properties.supportedLanguageSet().contains(clean)) {
            throw new IllegalArgumentException("Unsupported AI language: " + lang);
        }
        return clean;
    }

    public record PagedConversations(List<Conversation> items, int page, int size, long total) {}
    public record AuthorizedCitationSource(Citation citation, List<KnowledgeChunk> chunks) {}
}
