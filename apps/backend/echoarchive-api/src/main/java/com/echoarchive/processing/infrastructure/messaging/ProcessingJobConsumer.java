package com.echoarchive.processing.infrastructure.messaging;

import com.echoarchive.processing.domain.model.*;
import com.echoarchive.processing.domain.repository.ProcessedMessageRepository;
import com.echoarchive.processing.domain.repository.ProcessingJobRepository;
import com.echoarchive.processing.domain.service.ProcessingJobService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Kafka consumer for processing jobs
 */
@Component
public class ProcessingJobConsumer {
    
    private static final Logger log = LoggerFactory.getLogger(ProcessingJobConsumer.class);
    
    private final ProcessingJobService processingJobService;
    private final ProcessingJobRepository jobRepository;
    private final ProcessedMessageRepository processedMessageRepository;
    private final ObjectMapper objectMapper;
    
    public ProcessingJobConsumer(
        ProcessingJobService processingJobService,
        ProcessingJobRepository jobRepository,
        ProcessedMessageRepository processedMessageRepository,
        ObjectMapper objectMapper
    ) {
        this.processingJobService = processingJobService;
        this.jobRepository = jobRepository;
        this.processedMessageRepository = processedMessageRepository;
        this.objectMapper = objectMapper;
    }
    
    @KafkaListener(
        topics = "${processing.kafka.topics.processing-requested:echoarchive.processing.requested.v1}",
        groupId = "echoarchive-processing-workers"
    )
    public void consumeProcessingRequested(
        String message,
        Acknowledgment acknowledgment
    ) {
        try {
            var event = parseEvent(message);
            
            // Check idempotency
            if (isDuplicate(event)) {
                log.info("Duplicate event received, skipping: {}", event.getEventId());
                acknowledgment.acknowledge();
                return;
            }
            
            // Create processing job
            var job = processingJobService.createJob(
                event.getOrganizationId(),
                event.getMediaAssetId(),
                event.getProcessingType(),
                event.getProcessorVersion()
            );
            
            log.info("Created processing job {} for asset {}", job.getId(), event.getMediaAssetId());
            
            // Mark message as processed
            processedMessageRepository.save(ProcessedMessage.builder()
                .eventId(event.getEventId())
                .consumerName("processing-job-consumer")
                .processedAt(Instant.now())
                .build());
            
            acknowledgment.acknowledge();
            
        } catch (Exception e) {
            log.error("Error processing Kafka message", e);
            acknowledgment.nack(java.time.Duration.ofMillis(100)); // Requeue with delay
        }
    }
    
    private ProcessingRequestedEvent parseEvent(String message) throws Exception {
        var json = objectMapper.readTree(message);
        return ProcessingRequestedEvent.builder()
            .eventId(json.get("eventId").asText())
            .eventType(json.get("eventType").asText())
            .eventVersion(json.get("eventVersion").asInt())
            .organizationId(UUID.fromString(json.get("organizationId").asText()))
            .mediaAssetId(UUID.fromString(json.get("mediaAssetId").asText()))
            .processingType(json.get("processingType").asText())
            .processorVersion(json.get("processorVersion").asText())
            .correlationId(json.get("correlationId").asText())
            .createdAt(Instant.parse(json.get("createdAt").asText()))
            .build();
    }
    
    private boolean isDuplicate(ProcessingRequestedEvent event) {
        return processedMessageRepository.findByEventIdAndConsumerName(
            event.getEventId(), "processing-job-consumer"
        ).isPresent();
    }
    
    // Event classes
    static class ProcessingRequestedEvent {
        private final String eventId;
        private final String eventType;
        private final int eventVersion;
        private final UUID organizationId;
        private final UUID mediaAssetId;
        private final String processingType;
        private final String processorVersion;
        private final String correlationId;
        private final Instant createdAt;
        
        public ProcessingRequestedEvent(Builder builder) {
            this.eventId = builder.eventId;
            this.eventType = builder.eventType;
            this.eventVersion = builder.eventVersion;
            this.organizationId = builder.organizationId;
            this.mediaAssetId = builder.mediaAssetId;
            this.processingType = builder.processingType;
            this.processorVersion = builder.processorVersion;
            this.correlationId = builder.correlationId;
            this.createdAt = builder.createdAt;
        }
        
        public String getEventId() { return eventId; }
        public String getEventType() { return eventType; }
        public int getEventVersion() { return eventVersion; }
        public UUID getOrganizationId() { return organizationId; }
        public UUID getMediaAssetId() { return mediaAssetId; }
        public String getProcessingType() { return processingType; }
        public String getProcessorVersion() { return processorVersion; }
        public String getCorrelationId() { return correlationId; }
        public Instant getCreatedAt() { return createdAt; }
        
        public static Builder builder() {
            return new Builder();
        }
        
        public static class Builder {
            private String eventId;
            private String eventType;
            private int eventVersion;
            private UUID organizationId;
            private UUID mediaAssetId;
            private String processingType;
            private String processorVersion;
            private String correlationId;
            private Instant createdAt;
            
            public Builder eventId(String eventId) {
                this.eventId = eventId;
                return this;
            }
            
            public Builder eventType(String eventType) {
                this.eventType = eventType;
                return this;
            }
            
            public Builder eventVersion(int eventVersion) {
                this.eventVersion = eventVersion;
                return this;
            }
            
            public Builder organizationId(UUID organizationId) {
                this.organizationId = organizationId;
                return this;
            }
            
            public Builder mediaAssetId(UUID mediaAssetId) {
                this.mediaAssetId = mediaAssetId;
                return this;
            }
            
            public Builder processingType(String processingType) {
                this.processingType = processingType;
                return this;
            }
            
            public Builder processorVersion(String processorVersion) {
                this.processorVersion = processorVersion;
                return this;
            }
            
            public Builder correlationId(String correlationId) {
                this.correlationId = correlationId;
                return this;
            }
            
            public Builder createdAt(Instant createdAt) {
                this.createdAt = createdAt;
                return this;
            }
            
            public ProcessingRequestedEvent build() {
                return new ProcessingRequestedEvent(this);
            }
        }
    }
}
