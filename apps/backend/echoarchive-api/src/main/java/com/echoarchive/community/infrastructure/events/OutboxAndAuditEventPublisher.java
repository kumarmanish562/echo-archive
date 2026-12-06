package com.echoarchive.community.infrastructure.events;

import com.echoarchive.audit.domain.model.AuditLog;
import com.echoarchive.audit.domain.repository.AuditLogRepository;
import com.echoarchive.community.domain.port.CommunityEventPublisher;
import com.echoarchive.processing.domain.model.OutboxEvent;
import com.echoarchive.processing.domain.repository.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class OutboxAndAuditEventPublisher implements CommunityEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxAndAuditEventPublisher.class);

    private final OutboxRepository outboxRepository;
    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public OutboxAndAuditEventPublisher(
        OutboxRepository outboxRepository,
        AuditLogRepository auditLogRepository,
        ObjectMapper objectMapper
    ) {
        this.outboxRepository = outboxRepository;
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publishOutboxAndAudit(
        String topic,
        String eventType,
        UUID actorUserId,
        UUID organizationId,
        String resourceType,
        UUID resourceId,
        Map<String, Object> payloadMetadata
    ) {
        UUID eventId = UUID.randomUUID();
        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("eventId", eventId.toString());
        envelope.put("eventType", eventType);
        envelope.put("eventVersion", 1);
        envelope.put("occurredAt", Instant.now().toString());
        if (organizationId != null) envelope.put("organizationId", organizationId.toString());
        if (resourceId != null) envelope.put("resourceId", resourceId.toString());
        if (payloadMetadata != null) envelope.putAll(payloadMetadata);

        try {
            outboxRepository.save(OutboxEvent.builder()
                .id(eventId)
                .eventType(eventType)
                .routingKey(topic)
                .payload(objectMapper.writeValueAsString(envelope))
                .createdAt(Instant.now())
                .published(false)
                .build());
        } catch (Exception ex) {
            log.warn("Outbox event write failed [eventType={}]: {}", eventType, ex.getMessage());
        }

        try {
            auditLogRepository.save(AuditLog.builder()
                .id(UUID.randomUUID())
                .actorUserId(actorUserId)
                .organizationId(organizationId)
                .action(eventType)
                .resourceType(resourceType)
                .resourceId(resourceId)
                .metadata(envelope)
                .createdAt(Instant.now())
                .build());
        } catch (Exception ex) {
            log.warn("Audit log write failed [action={}]: {}", eventType, ex.getMessage());
        }
    }
}
