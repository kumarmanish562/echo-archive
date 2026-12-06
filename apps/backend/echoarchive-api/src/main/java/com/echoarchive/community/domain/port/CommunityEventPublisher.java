package com.echoarchive.community.domain.port;

import java.util.Map;
import java.util.UUID;

public interface CommunityEventPublisher {

    void publishOutboxAndAudit(
        String topic,
        String eventType,
        UUID actorUserId,
        UUID organizationId,
        String resourceType,
        UUID resourceId,
        Map<String, Object> payloadMetadata
    );
}
