package com.echoarchive.community.api;

import com.echoarchive.community.api.dto.DiscussionDtos.*;
import com.echoarchive.community.domain.model.*;
import com.echoarchive.community.domain.port.CommunityAuthorizationPort;
import com.echoarchive.community.domain.service.DiscussionService;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/community")
public class DiscussionController {

    private final DiscussionService discussionService;
    private final CommunityAuthorizationPort authorizationPort;

    public DiscussionController(DiscussionService discussionService, CommunityAuthorizationPort authorizationPort) {
        this.discussionService = discussionService;
        this.authorizationPort = authorizationPort;
    }

    @PostMapping("/discussions")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Discussion> createDiscussion(
        @CurrentUser UUID userId,
        Authentication authentication,
        @Valid @RequestBody CreateDiscussionRequest req
    ) {
        return ResponseEntity.ok(discussionService.createDiscussion(
            userId, authorizationPort.isPlatformAdmin(authentication),
            req.organizationId(), req.collectionId(), req.archiveRecordId(),
            req.title(), req.description(), req.category(), req.visibility()
        ));
    }

    @GetMapping("/discussions")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Discussion>> listDiscussions(
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestParam(required = false) UUID organizationId,
        @RequestParam(required = false) UUID archiveRecordId,
        @RequestParam(required = false) DiscussionCategory category,
        @RequestParam(required = false) DiscussionStatus status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(discussionService.listDiscussions(
            userId, authorizationPort.isPlatformAdmin(authentication),
            organizationId, archiveRecordId, category, status, page, size
        ));
    }

    @GetMapping("/discussions/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Discussion> getDiscussion(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication
    ) {
        return ResponseEntity.ok(discussionService.getDiscussion(
            id, userId, authorizationPort.isPlatformAdmin(authentication)
        ));
    }

    @PatchMapping("/discussions/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Discussion> updateDiscussion(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication,
        @Valid @RequestBody UpdateDiscussionRequest req
    ) {
        return ResponseEntity.ok(discussionService.updateDiscussion(
            id, userId, authorizationPort.isPlatformAdmin(authentication), req.title(), req.description()
        ));
    }

    @PostMapping("/discussions/{id}/comments")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DiscussionComment> addComment(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication,
        @Valid @RequestBody AddCommentRequest req
    ) {
        return ResponseEntity.ok(discussionService.addComment(
            id, userId, authorizationPort.isPlatformAdmin(authentication),
            req.parentCommentId(), req.content(), req.mentionedUserIds()
        ));
    }

    @GetMapping("/discussions/{id}/comments")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<DiscussionComment>> listComments(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "50") int size
    ) {
        return ResponseEntity.ok(discussionService.listComments(
            id, userId, authorizationPort.isPlatformAdmin(authentication), page, size
        ));
    }

    @PatchMapping("/comments/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DiscussionComment> editComment(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        @Valid @RequestBody UpdateCommentRequest req
    ) {
        return ResponseEntity.ok(discussionService.editOwnComment(id, userId, req.content()));
    }

    @DeleteMapping("/comments/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> deleteComment(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication
    ) {
        discussionService.deleteOwnComment(id, userId, authorizationPort.isPlatformAdmin(authentication));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/discussions/{id}/follow")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> follow(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication
    ) {
        discussionService.follow(id, userId, authorizationPort.isPlatformAdmin(authentication));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/discussions/{id}/follow")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> unfollow(
        @PathVariable UUID id,
        @CurrentUser UUID userId
    ) {
        discussionService.unfollow(id, userId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/discussions/{id}/resolve")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Discussion> resolve(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestBody(required = false) ResolveDiscussionRequest req
    ) {
        return ResponseEntity.ok(discussionService.resolveDiscussion(
            id, userId, authorizationPort.isPlatformAdmin(authentication),
            req != null ? req.status() : DiscussionStatus.RESOLVED
        ));
    }
}
