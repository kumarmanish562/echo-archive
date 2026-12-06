# Notification & Transactional Outbox Events

- Outbox contract: [contracts/events/community-events.json](../../../contracts/events/community-events.json).
- `OutboxAndAuditEventPublisher` persists versioned events (`echoarchive.community.*`) into Phase 06 `outbox_events` and Phase 03 `audit_logs` within the transaction without exposing private contribution text.
- In-app notifications (`community_notifications`) check recipient organization visibility and `community_notification_preferences` (`discussion_replies`, `mentions`, `contribution_updates`, `review_notifications`, `moderation_notifications`) before delivery, working synchronously offline/locally or via optional `CommunityKafkaNotificationConsumer` (`processed_messages` idempotent deduplication).
