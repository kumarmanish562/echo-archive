package com.echoarchive.community.api.dto;

import com.echoarchive.community.domain.model.DiscussionCategory;
import com.echoarchive.community.domain.model.DiscussionStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public final class DiscussionDtos {
    private DiscussionDtos() {}

    public record CreateDiscussionRequest(
        UUID organizationId,
        UUID collectionId,
        UUID archiveRecordId,
        @NotBlank @Size(max = 250) String title,
        @NotBlank @Size(max = 5000) String description,
        DiscussionCategory category,
        String visibility
    ) {}

    public record UpdateDiscussionRequest(
        @Size(max = 250) String title,
        @Size(max = 5000) String description
    ) {}

    public record ResolveDiscussionRequest(DiscussionStatus status) {}

    public record AddCommentRequest(
        UUID parentCommentId,
        @NotBlank @Size(max = 5000) String content,
        List<UUID> mentionedUserIds
    ) {}

    public record UpdateCommentRequest(@NotBlank @Size(max = 5000) String content) {}
}
