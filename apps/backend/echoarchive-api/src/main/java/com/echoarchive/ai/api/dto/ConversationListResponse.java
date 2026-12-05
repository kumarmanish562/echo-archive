package com.echoarchive.ai.api.dto;

import com.echoarchive.ai.domain.model.Conversation;
import com.echoarchive.ai.domain.service.AiConversationService.PagedConversations;

import java.util.List;

public record ConversationListResponse(
    List<Conversation> conversations,
    int page,
    int size,
    long total
) {
    public static ConversationListResponse from(PagedConversations p) {
        return new ConversationListResponse(p.items(), p.page(), p.size(), p.total());
    }
}
