package com.echoarchive.community.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DiscussionComment(
    UUID id,
    UUID discussionId,
    UUID parentCommentId,
    UUID createdBy,
    String content,
    List<UUID> mentionedUserIds,
    int helpfulCount,
    int depth,
    CommentStatus status,
    long version,
    Instant createdAt,
    Instant updatedAt
) {
    public enum CommentStatus {
        ACTIVE,
        EDITED,
        DELETED,
        HIDDEN,
        REMOVED
    }
}
