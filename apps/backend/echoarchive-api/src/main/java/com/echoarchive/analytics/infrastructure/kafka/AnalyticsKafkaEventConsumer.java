package com.echoarchive.analytics.infrastructure.kafka;

import com.echoarchive.analytics.domain.model.AnalyticsEnums.AnalyticsEventType;
import com.echoarchive.analytics.domain.service.AnalyticsEventService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "analytics", name = "kafka-enabled", havingValue = "true")
public class AnalyticsKafkaEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsKafkaEventConsumer.class);

    private final AnalyticsEventService eventService;
    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    public AnalyticsKafkaEventConsumer(
        AnalyticsEventService eventService,
        JdbcTemplate jdbc,
        ObjectMapper objectMapper
    ) {
        this.eventService = eventService;
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "echoarchive.analytics.events.v1", groupId = "echoarchive-analytics")
    public void consume(String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            String eventId = root.path("eventId").asText("");
            if (eventId.isBlank()) {
                return;
            }
            Integer seen = jdbc.queryForObject(
                "SELECT COUNT(*) FROM processed_messages WHERE event_id = ? AND consumer_name = 'analytics-consumer'",
                Integer.class,
                eventId
            );
            if (seen != null && seen > 0) {
                return;
            }
            AnalyticsEventType type = AnalyticsEventType.valueOf(root.path("eventType").asText());
            UUID orgId = parseUuid(root.path("organizationId").asText(null));
            UUID recId = parseUuid(root.path("archiveRecordId").asText(null));
            UUID actorId = parseUuid(root.path("actorId").asText(null));
            String sessionId = root.path("sessionId").asText(null);
            String source = root.path("source").asText("BACKEND");
            Instant occurredAt = root.hasNonNull("occurredAt") ? Instant.parse(root.get("occurredAt").asText()) : Instant.now();
            @SuppressWarnings("unchecked")
            Map<String, Object> metadata = root.has("metadata")
                ? objectMapper.convertValue(root.get("metadata"), Map.class)
                : Map.of();

            eventService.ingestEvent(eventId, type, orgId, recId, actorId, sessionId, source, occurredAt, metadata);
            jdbc.update(
                "INSERT INTO processed_messages (id, event_id, consumer_name) VALUES (?, ?, 'analytics-consumer') ON CONFLICT DO NOTHING",
                UUID.randomUUID(),
                eventId
            );
        } catch (Exception ex) {
            log.warn("Skipped invalid analytics Kafka event without failing producer workflow: {}", ex.getMessage());
        }
    }

    private UUID parseUuid(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
