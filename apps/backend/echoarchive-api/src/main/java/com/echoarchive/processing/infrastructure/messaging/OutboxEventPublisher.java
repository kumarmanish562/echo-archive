package com.echoarchive.processing.infrastructure.messaging;

import com.echoarchive.processing.domain.model.OutboxEvent;
import com.echoarchive.processing.domain.repository.OutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Outbox event publisher for reliable event delivery
 */
@Component
public class OutboxEventPublisher {
    
    private static final Logger log = LoggerFactory.getLogger(OutboxEventPublisher.class);
    
    private final OutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String kafkaTopic;
    
    public OutboxEventPublisher(
        OutboxRepository outboxRepository,
        KafkaTemplate<String, String> kafkaTemplate
    ) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaTopic = "echoarchive.processing.events.v1";
    }
    
    @Scheduled(fixedDelay = 5000) // Run every 5 seconds
    public void publishPendingEvents() {
        try {
            List<OutboxEvent> events = outboxRepository.findUnpublishedEvents(100);
            
            for (OutboxEvent event : events) {
                publishEvent(event);
            }
            
        } catch (Exception e) {
            log.error("Error publishing outbox events", e);
        }
    }
    
    private void publishEvent(OutboxEvent event) {
        try {
            CompletableFuture<SendResult<String, String>> future = kafkaTemplate.send(
                kafkaTopic,
                event.getRoutingKey(),
                event.getPayload()
            );
            
            future.whenComplete((result, exception) -> {
                if (exception == null) {
                    log.info("Event {} published successfully", event.getId());
                    outboxRepository.markPublished(event.getId());
                } else {
                    log.error("Failed to publish event {}: {}", event.getId(), exception.getMessage());
                }
            });
            
        } catch (Exception e) {
            log.error("Error publishing event {}", event.getId(), e);
        }
    }
}
