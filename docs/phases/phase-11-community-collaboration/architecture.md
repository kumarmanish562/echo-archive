# Phase 11 Architecture (`com.echoarchive.community`)

Implemented inside the EchoArchive Spring Boot modular monolith:
- `api/`: 7 controllers (`CommunityProfileController`, `DiscussionController`, `AnnotationController`, `ContributionController`, `ReviewController`, `ReportController`, `NotificationController`), RFC 9457 `CommunityExceptionHandler`, and DTO records.
- `domain/model` & `domain/port`: immutable Java 21 domain records/enums and ports (`CommunityRepository`, `CommunityAuthorizationPort`, `ArchiveIntegrationPort`, `CommunityEventPublisher`).
- `domain/service`: `CommunityProfileService`, `DiscussionService`, `AnnotationService`, `ContributionAndReviewService`, `ModerationService`, `CommunityNotificationService`.
- `infrastructure`: `JdbcCommunityRepository` (optimistic locking on `version`), `LiveCommunityAuthorizationAdapter`, `ArchiveModuleIntegrationAdapter` (delegating to `ArchiveRecordService.applyApprovedCommunityContribution`), `OutboxAndAuditEventPublisher`, and optional `CommunityKafkaNotificationConsumer`.
