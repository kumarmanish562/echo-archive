package com.echoarchive.community.api.dto;

import com.echoarchive.community.domain.model.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ContributionAndAnnotationDtos {
    private ContributionAndAnnotationDtos() {}

    public record CreateAnnotationRequest(
        @NotNull UUID archiveRecordId,
        @NotNull AnnotationTargetType targetType,
        UUID targetId,
        Map<String, Object> targetReference,
        @NotBlank @Size(max = 5000) String content,
        AnnotationType annotationType
    ) {}

    public record UpdateAnnotationRequest(
        @NotBlank @Size(max = 5000) String content,
        boolean reanchorToCurrentVersion
    ) {}

    public record CreateContributionRequest(
        @NotNull UUID archiveRecordId,
        @NotNull ContributionType contributionType,
        @NotBlank @Size(max = 250) String title,
        @NotNull Map<String, Object> proposedContent,
        List<Map<String, Object>> supportingReferences,
        boolean submitImmediately,
        @Size(max = 255) String idempotencyKey
    ) {}

    public record UpdateContributionRequest(
        @Size(max = 250) String title,
        Map<String, Object> proposedContent,
        List<Map<String, Object>> supportingReferences
    ) {}

    public record SubmitReviewRequest(
        @NotNull ReviewDecision decision,
        @NotBlank @Size(max = 2000) String reviewComment
    ) {}

    public record CreateReportRequest(
        UUID organizationId,
        @NotNull ReportTargetType targetType,
        @NotNull UUID targetId,
        @NotNull ReportReason reason,
        @Size(max = 2000) String description
    ) {}

    public record ModerationActionRequest(
        @NotNull ModerationActionType action,
        @NotBlank @Size(max = 2000) String rationale
    ) {}
}
