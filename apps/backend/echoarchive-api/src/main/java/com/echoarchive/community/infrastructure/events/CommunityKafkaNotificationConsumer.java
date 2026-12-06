package com.echoarchive.community.infrastructure.events;

import com.echoarchive.community.domain.service.CommunityNotificationService;
import com.echoarchive.processing.domain.model.ProcessedMessage;
import com.echoarchive.processing.domain.repository.ProcessedMessageRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "community.kafka", name = "enabled", havingValue = "true")
public class CommunityKafkaNotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(CommunityKafkaNotificationConsumer.class);
    private static final String CONSUMER_NAME = "community-notification-consumer";

    private final CommunityNotificationService notificationService;
    private final ProcessedMessageRepository processedMessageRepository;
    private final ObjectMapper objectMapper;

    public CommunityKafkaNotificationConsumer(
        CommunityNotificationService notificationService,
        ProcessedMessageRepository processedMessageRepository,
        ObjectMapper objectMapper
    ) {
        this.notificationService = notificationService;
        this.processedMessageRepository = processedMessageRepository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "echoarchive.community.notification.requested.v1", groupId = "echoarchive-community-notifications")
    public void onNotificationEvent(String payload, Acknowledgment ack) {
        try {
            JsonNode json = objectMapper.readTree(payload);
            String eventId = json.path("eventId").asText();
            if (eventId.isBlank() || processedMessageRepository.findByEventIdAndConsumerName(eventId, CONSUMER_NAME).isPresent()) {
                ack.acknowledge();
                return;
            }
            UUID recipient = UUID.fromString(json.path("recipientUserId").asText());
            UUID orgScope = json.hasNonNull("organizationId") ? UUID.fromString(json.get("organizationId").asText()) : null;
            UUID resourceId = UUID.fromString(json.path("resourceId").asText());

            notificationService.notifyUser(
                recipient,
                orgScope,
                json.path("notificationType").asText("DISCUSSION_REPLY"),
                json.path("title").asText("Community Notification"),
                json.path("message").asText(""),
                json.path("resourceType").asText("DISCUSSION"),
                resourceId
            );

            processedMessageRepository.save(ProcessedMessage.builder()
                .id(UUID.randomUUID())
                .eventId(eventId)
                .consumerName(CONSUMER_NAME)
                .processedAt(Instant.now())
                .build());
            ack.acknowledge();
        } catch (Exception ex) {
            log.error("Failed processing community notification Kafka event", ex);
            ack.nack(Duration.ofMillis(200));
        }
    }
}
