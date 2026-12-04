package com.echoarchive.search.infrastructure.messaging;

import com.echoarchive.processing.domain.model.ProcessedMessage;
import com.echoarchive.processing.domain.repository.ProcessedMessageRepository;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.service.IndexingJobOrchestrator;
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

/**
 * Kafka consumer for incremental search re-indexing events with idempotent message tracking.
 */
@Component
@ConditionalOnProperty(prefix = "search.kafka", name = "enabled", havingValue = "true")
public class SearchIndexingEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(SearchIndexingEventConsumer.class);
    private static final String CONSUMER_NAME = "search-indexing-consumer";

    private final IndexingJobOrchestrator orchestrator;
    private final ProcessedMessageRepository processedMessageRepository;
    private final ObjectMapper objectMapper;

    public SearchIndexingEventConsumer(
        IndexingJobOrchestrator orchestrator,
        ProcessedMessageRepository processedMessageRepository,
        ObjectMapper objectMapper
    ) {
        this.orchestrator = orchestrator;
        this.processedMessageRepository = processedMessageRepository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
        topics = "${search.kafka.topics.indexing-requested:echoarchive.search.indexing.v1}",
        groupId = "echoarchive-search-indexers"
    )
    public void onIndexingEvent(String message, Acknowledgment acknowledgment) {
        try {
            JsonNode json = objectMapper.readTree(message);
            String eventId = json.path("eventId").asText();
            if (eventId.isBlank()) {
                acknowledgment.acknowledge();
                return;
            }
            if (processedMessageRepository.findByEventIdAndConsumerName(eventId, CONSUMER_NAME).isPresent()) {
                log.debug("Skipping duplicate search indexing event {}", eventId);
                acknowledgment.acknowledge();
                return;
            }

            KnowledgeSourceType sourceType = KnowledgeSourceType.valueOf(json.path("sourceType").asText());
            UUID sourceId = UUID.fromString(json.path("sourceId").asText());
            UUID orgId = json.hasNonNull("organizationId") ? UUID.fromString(json.get("organizationId").asText()) : null;
            UUID requestedBy = json.hasNonNull("requestedBy") ? UUID.fromString(json.get("requestedBy").asText()) : null;

            orchestrator.triggerIncrementalSourceReindex(sourceType, sourceId, orgId, "kafka:" + eventId, requestedBy);

            processedMessageRepository.save(ProcessedMessage.builder()
                .id(UUID.randomUUID())
                .eventId(eventId)
                .consumerName(CONSUMER_NAME)
                .processedAt(Instant.now())
                .build());
            acknowledgment.acknowledge();
        } catch (Exception ex) {
            log.error("Failed processing search indexing Kafka event", ex);
            acknowledgment.nack(Duration.ofMillis(200));
        }
    }
}
