package com.echoarchive.analytics.domain.service;

import com.echoarchive.analytics.domain.model.AnalyticsModels.AnalyticsPeriod;
import com.echoarchive.analytics.domain.model.AnalyticsModels.DimensionCount;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Authoritative metric calculation, zero-denominator handling, timezone period validation,
 * and small-group privacy suppression formulas.
 */
@Service
public class MetricCalculationService {

    public Double percentage(long numerator, long denominator) {
        if (denominator <= 0 || numerator < 0) {
            return null;
        }
        double pct = (numerator * 100.0) / denominator;
        return Math.round(pct * 10.0) / 10.0;
    }

    public Double growthPercentage(long current, long previous) {
        if (previous <= 0) {
            return null;
        }
        double pct = ((current - previous) * 100.0) / previous;
        return Math.round(pct * 10.0) / 10.0;
    }

    public List<DimensionCount> suppressSmallGroups(List<DimensionCount> items, int minGroupSize, boolean applySuppression) {
        if (items == null) {
            return List.of();
        }
        if (!applySuppression || minGroupSize <= 1) {
            return items;
        }
        return items.stream()
            .map(item -> {
                if (item.count() != null && item.count() > 0 && item.count() < minGroupSize) {
                    return new DimensionCount(
                        item.dimensionKey(),
                        item.dimensionLabel(),
                        null,
                        true,
                        "Suppressed (< " + minGroupSize + " records) to protect cultural and contributor privacy"
                    );
                }
                return item;
            })
            .toList();
    }

    public AnalyticsPeriod resolveAndValidatePeriod(
        LocalDate from,
        LocalDate to,
        int defaultDays,
        int maxDays,
        String timezone
    ) {
        String tz = resolveTimezone(timezone);
        LocalDate effectiveTo = to != null ? to : LocalDate.now(ZoneId.of(tz));
        LocalDate effectiveFrom = from != null ? from : effectiveTo.minusDays(Math.max(defaultDays, 1));
        if (effectiveFrom.isAfter(effectiveTo)) {
            throw new IllegalArgumentException("from date cannot be after to date");
        }
        long span = ChronoUnit.DAYS.between(effectiveFrom, effectiveTo);
        if (span > maxDays) {
            throw new IllegalArgumentException("Requested analytics date range exceeds maximum allowed days (" + maxDays + ")");
        }
        return new AnalyticsPeriod(effectiveFrom, effectiveTo, tz);
    }

    private String resolveTimezone(String timezone) {
        if (timezone == null || timezone.isBlank()) {
            return "UTC";
        }
        try {
            return ZoneId.of(timezone.trim()).getId();
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid timezone identifier: " + timezone);
        }
    }
}
