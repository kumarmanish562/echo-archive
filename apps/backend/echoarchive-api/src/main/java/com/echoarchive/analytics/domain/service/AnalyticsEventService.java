package com.echoarchive.analytics.domain.service;

import com.echoarchive.analytics.config.AnalyticsProperties;
import com.echoarchive.analytics.domain.model.AnalyticsEnums.AnalyticsEventType;
import com.echoarchive.analytics.domain.model.AnalyticsModels.AnalyticsEvent;
import com.echoarchive.analytics.domain.port.AnalyticsRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Privacy-minimized, idempotent analytics event ingestion service.
 * Strips forbidden private/sensitive keys (full search queries, private comments, IP addresses, coordinates).
 */
@Service
public class AnalyticsEventService {

    private static final Set<String> FORBIDDEN_METADATA_KEYS = Set.of(
        "querytext", "questiontext", "prompt", "comment", "content",
        "ip", "ipaddress", "latitude", "longitude", "coordinates", "email"
    );

    private final AnalyticsRepository repository;
    private final AnalyticsProperties properties;
    private final MeterRegistry meterRegistry;

    public AnalyticsEventService(
        AnalyticsRepository repository,
        AnalyticsProperties properties,
        @Nullable MeterRegistry meterRegistry
    ) {
        this.repository = repository;
        this.properties = properties;
        this.meterRegistry = meterRegistry;
    }

    public boolean ingestEvent(
        String eventId,
        AnalyticsEventType eventType,
        UUID organizationId,
        UUID archiveRecordId,
        UUID actorId,
        String sessionId,
        String source,
        Instant occurredAt,
        Map<String, Object> rawMetadata
    ) {
        if (!properties.isEnabled() || !properties.isEventsEnabled()) {
            return false;
        }
        if (eventId == null || eventId.isBlank() || eventType == null) {
            incrementCounter("analytics.events.rejected");
            throw new IllegalArgumentException("eventId and eventType are required");
        }
        incrementCounter("analytics.events.received");
        Instant ts = occurredAt != null ? occurredAt : Instant.now();
        Instant retention = ts.plus(Math.max(properties.getEventRetentionDays(), 1), ChronoUnit.DAYS);
        Map<String, Object> sanitized = sanitizeMetadata(rawMetadata);

        AnalyticsEvent event = new AnalyticsEvent(
            UUID.randomUUID(),
            eventId.trim(),
            eventType,
            organizationId,
            archiveRecordId,
            actorId,
            sessionId != null ? sessionId.trim() : null,
            source != null && !source.isBlank() ? source.trim().toUpperCase(Locale.ROOT) : "WEB",
            1,
            ts,
            sanitized,
            retention
        );

        boolean inserted = repository.insertEventIfAbsent(event);
        if (!inserted) {
            incrementCounter("analytics.events.duplicate");
        }
        return inserted;
    }

    public Map<String, Object> sanitizeMetadata(Map<String, Object> raw) {
        if (raw == null || raw.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> safe = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : raw.entrySet()) {
            if (entry.getKey() == null) continue;
            String normalizedKey = entry.getKey().trim().toLowerCase(Locale.ROOT);
            if (FORBIDDEN_METADATA_KEYS.contains(normalizedKey)) {
                continue;
            }
            Object val = entry.getValue();
            if (val instanceof String s && s.length() > 120) {
                safe.put(entry.getKey(), s.substring(0, 120));
            } else {
                safe.put(entry.getKey(), val);
            }
        }
        return safe;
    }

    private void incrementCounter(String name) {
        if (meterRegistry != null) {
            meterRegistry.counter(name).increment();
        }
    }
}
