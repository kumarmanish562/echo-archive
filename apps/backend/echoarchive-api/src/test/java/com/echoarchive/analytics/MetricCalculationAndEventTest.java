package com.echoarchive.analytics;

import com.echoarchive.analytics.config.AnalyticsProperties;
import com.echoarchive.analytics.domain.model.AnalyticsEnums.AnalyticsEventType;
import com.echoarchive.analytics.domain.model.AnalyticsModels.DimensionCount;
import com.echoarchive.analytics.domain.port.AnalyticsRepository;
import com.echoarchive.analytics.domain.service.AnalyticsEventService;
import com.echoarchive.analytics.domain.service.MetricCalculationService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MetricCalculationAndEventTest {

    private final MetricCalculationService calc = new MetricCalculationService();

    @Test
    void handlesZeroDenominatorsAndSmallGroupSuppressionSafely() {
        assertNull(calc.percentage(0, 0));
        assertNull(calc.growthPercentage(10, 0));
        assertEquals(67.2, calc.percentage(840, 1250));

        List<DimensionCount> raw = List.of(
            new DimensionCount("raipur", "Raipur", 42L, false, null),
            new DimensionCount("sensitive-hamlet", "Sensitive Area", 3L, false, null)
        );
        List<DimensionCount> suppressed = calc.suppressSmallGroups(raw, 5, true);
        assertEquals(42L, suppressed.get(0).count());
        assertFalse(suppressed.get(0).suppressed());
        assertNull(suppressed.get(1).count());
        assertTrue(suppressed.get(1).suppressed());
    }

    @Test
    void validatesDateRangeAndTimezoneStrictly() {
        assertThrows(IllegalArgumentException.class, () ->
            calc.resolveAndValidatePeriod(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 1, 1), 30, 730, "UTC")
        );
        assertThrows(IllegalArgumentException.class, () ->
            calc.resolveAndValidatePeriod(LocalDate.of(2020, 1, 1), LocalDate.of(2026, 1, 1), 30, 730, "UTC")
        );
        assertThrows(IllegalArgumentException.class, () ->
            calc.resolveAndValidatePeriod(null, null, 30, 730, "Invalid/Zone")
        );
        var valid = calc.resolveAndValidatePeriod(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 1), 30, 730, "Asia/Kolkata");
        assertEquals("Asia/Kolkata", valid.timezone());
    }

    @Test
    void stripsPrivateFieldsAndDeduplicatesAnalyticsEvents() {
        AnalyticsRepository repo = mock(AnalyticsRepository.class);
        AnalyticsProperties props = new AnalyticsProperties();
        AnalyticsEventService service = new AnalyticsEventService(repo, props, null);

        when(repo.insertEventIfAbsent(any())).thenReturn(true, false);

        Map<String, Object> unsafeMetadata = Map.of(
            "category", "FOLKLORE",
            "languageCode", "hne",
            "queryText", "private search phrase",
            "ipAddress", "192.168.1.5",
            "latitude", 21.25,
            "comment", "sensitive user text"
        );
        boolean first = service.ingestEvent(
            "evt-100", AnalyticsEventType.SEARCH_PERFORMED,
            UUID.randomUUID(), null, UUID.randomUUID(), "sess-1", "WEB", Instant.now(), unsafeMetadata
        );
        boolean second = service.ingestEvent(
            "evt-100", AnalyticsEventType.SEARCH_PERFORMED,
            UUID.randomUUID(), null, UUID.randomUUID(), "sess-1", "WEB", Instant.now(), unsafeMetadata
        );

        assertTrue(first);
        assertFalse(second);

        Map<String, Object> sanitized = service.sanitizeMetadata(unsafeMetadata);
        assertEquals("FOLKLORE", sanitized.get("category"));
        assertFalse(sanitized.containsKey("queryText"));
        assertFalse(sanitized.containsKey("ipAddress"));
        assertFalse(sanitized.containsKey("latitude"));
        assertFalse(sanitized.containsKey("comment"));
    }
}
