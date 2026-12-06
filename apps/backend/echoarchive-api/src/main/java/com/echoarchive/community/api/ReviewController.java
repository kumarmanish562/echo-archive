package com.echoarchive.community.api;

import com.echoarchive.community.api.dto.ContributionAndAnnotationDtos.SubmitReviewRequest;
import com.echoarchive.community.domain.model.ContributionReview;
import com.echoarchive.community.domain.model.ContributionStatus;
import com.echoarchive.community.domain.model.KnowledgeContribution;
import com.echoarchive.community.domain.port.CommunityAuthorizationPort;
import com.echoarchive.community.domain.service.ContributionAndReviewService;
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
public class ReviewController {

    private final ContributionAndReviewService service;
    private final CommunityAuthorizationPort authorizationPort;

    public ReviewController(ContributionAndReviewService service, CommunityAuthorizationPort authorizationPort) {
        this.service = service;
        this.authorizationPort = authorizationPort;
    }

    @GetMapping("/reviews/queue")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<KnowledgeContribution>> reviewQueue(
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestParam(required = false) UUID organizationId,
        @RequestParam(required = false) ContributionStatus status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(service.listReviewQueue(
            organizationId, userId, authorizationPort.isPlatformAdmin(authentication), status, page, size
        ));
    }

    @PostMapping("/contributions/{id}/review")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ContributionReview> submitReview(
        @PathVariable UUID id,
        @CurrentUser UUID reviewerId,
        Authentication authentication,
        @Valid @RequestBody SubmitReviewRequest req
    ) {
        return ResponseEntity.ok(service.reviewContribution(
            id, reviewerId, authorizationPort.isPlatformAdmin(authentication),
            req.decision(), req.reviewComment()
        ));
    }

    @GetMapping("/contributions/{id}/reviews")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<ContributionReview>> listReviews(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication
    ) {
        return ResponseEntity.ok(service.listReviews(
            id, userId, authorizationPort.isPlatformAdmin(authentication)
        ));
    }
}
