package com.echoarchive.discovery.domain.service;

import com.echoarchive.discovery.domain.model.DiscoveryEnums.CalendarSystem;
import com.echoarchive.discovery.domain.model.DiscoveryEnums.DatePrecision;
import com.echoarchive.discovery.domain.model.DiscoveryEnums.DateType;
import com.echoarchive.discovery.domain.model.TimelineAndRelationshipModels.TemporalRange;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * Historical date normalization, BCE chronology support, uncertainty preservation,
 * and interval intersection logic.
 *
 * Chronology convention:
 * - Positive years represent Common Era (CE), e.g., 1947 = 1947 CE.
 * - Negative years represent Before Common Era (BCE), e.g., -300 = 300 BCE.
 * - Unknown dates remain unplaced (sortYear = null) and are never fabricated into exact years.
 */
@Service
public class HistoricalDateService {

    private static final int APPROXIMATE_PADDING_YEARS = 10;

    public NormalizedTemporal normalize(
        DateType dateType,
        DatePrecision precision,
        LocalDate startDate,
        LocalDate endDate,
        Integer startYear,
        Integer endYear,
        Integer approximateYear,
        CalendarSystem calendarSystem,
        String displayDate
    ) {
        if (dateType == null) {
            throw new IllegalArgumentException("dateType is required");
        }
        DatePrecision resolvedPrecision = precision != null ? precision : DatePrecision.UNKNOWN;
        CalendarSystem resolvedCal = calendarSystem != null ? calendarSystem : CalendarSystem.GREGORIAN;

        Integer normStart = startYear != null ? startYear : (startDate != null ? startDate.getYear() : null);
        Integer normEnd = endYear != null ? endYear : (endDate != null ? endDate.getYear() : null);

        if (normStart != null && normEnd != null && normStart > normEnd) {
            throw new IllegalArgumentException("startYear cannot be greater than endYear");
        }
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("startDate cannot be after endDate");
        }

        if (resolvedPrecision == DatePrecision.EXACT && normStart == null && startDate == null) {
            throw new IllegalArgumentException("EXACT precision requires startDate or startYear");
        }
        if (resolvedPrecision == DatePrecision.BEFORE && normEnd == null && approximateYear == null) {
            throw new IllegalArgumentException("BEFORE precision requires endYear or approximateYear");
        }
        if (resolvedPrecision == DatePrecision.AFTER && normStart == null && approximateYear == null) {
            throw new IllegalArgumentException("AFTER precision requires startYear or approximateYear");
        }

        Double sortYear = computeSortYear(resolvedPrecision, normStart, normEnd, approximateYear);
        String resolvedDisplay = (displayDate != null && !displayDate.isBlank())
            ? displayDate.trim()
            : formatDisplayDate(resolvedPrecision, startDate, endDate, normStart, normEnd, approximateYear, resolvedCal);

        return new NormalizedTemporal(
            resolvedPrecision,
            normStart,
            normEnd,
            approximateYear,
            sortYear,
            resolvedCal,
            resolvedDisplay
        );
    }

    public TemporalRange toRange(
        DatePrecision precision,
        Integer startYear,
        Integer endYear,
        Integer approximateYear
    ) {
        if (precision == null || precision == DatePrecision.UNKNOWN) {
            return new TemporalRange(null, null, false, false, true);
        }
        return switch (precision) {
            case EXACT -> new TemporalRange(startYear, endYear != null ? endYear : startYear, false, false, false);
            case BEFORE -> {
                Integer upper = endYear != null ? endYear : (approximateYear != null ? approximateYear : startYear);
                yield new TemporalRange(null, upper, true, false, upper == null);
            }
            case AFTER -> {
                Integer lower = startYear != null ? startYear : approximateYear;
                yield new TemporalRange(lower, null, false, true, lower == null);
            }
            case RANGE, CENTURY, DECADE -> new TemporalRange(startYear, endYear, startYear == null, endYear == null, startYear == null && endYear == null);
            case APPROXIMATE -> {
                if (startYear != null || endYear != null) {
                    yield new TemporalRange(startYear, endYear, startYear == null, endYear == null, false);
                }
                if (approximateYear == null) {
                    yield new TemporalRange(null, null, false, false, true);
                }
                yield new TemporalRange(
                    approximateYear - APPROXIMATE_PADDING_YEARS,
                    approximateYear + APPROXIMATE_PADDING_YEARS,
                    false,
                    false,
                    false
                );
            }
            case UNKNOWN -> new TemporalRange(null, null, false, false, true);
        };
    }

    /**
     * Checks whether a historical event interval overlaps the requested filter [filterFrom, filterTo].
     * Unknown dates are excluded when an explicit time filter is active, never matched via guessed years.
     */
    public boolean intersects(
        DatePrecision precision,
        Integer startYear,
        Integer endYear,
        Integer approximateYear,
        Integer filterFromYear,
        Integer filterToYear
    ) {
        if (filterFromYear == null && filterToYear == null) {
            return true;
        }
        TemporalRange range = toRange(precision, startYear, endYear, approximateYear);
        if (range.unknown()) {
            return false;
        }
        if (filterToYear != null && !range.openStart() && range.startYear() != null && range.startYear() > filterToYear) {
            return false;
        }
        if (filterFromYear != null && !range.openEnd() && range.endYear() != null && range.endYear() < filterFromYear) {
            return false;
        }
        return true;
    }

    private Double computeSortYear(DatePrecision precision, Integer startYear, Integer endYear, Integer approximateYear) {
        if (precision == DatePrecision.UNKNOWN) {
            return null;
        }
        if (approximateYear != null) {
            return approximateYear.doubleValue();
        }
        if (startYear != null && endYear != null) {
            return (startYear + endYear) / 2.0;
        }
        if (startYear != null) {
            return startYear.doubleValue();
        }
        if (endYear != null) {
            return endYear.doubleValue();
        }
        return null;
    }

    private String formatDisplayDate(
        DatePrecision precision,
        LocalDate startDate,
        LocalDate endDate,
        Integer startYear,
        Integer endYear,
        Integer approximateYear,
        CalendarSystem calendarSystem
    ) {
        String calSuffix = calendarSystem == CalendarSystem.GREGORIAN ? "" : " (" + calendarSystem.name() + ")";
        return switch (precision) {
            case EXACT -> (startDate != null ? startDate.toString() : formatYear(startYear)) + calSuffix;
            case APPROXIMATE -> "Around " + formatYear(approximateYear != null ? approximateYear : startYear) + calSuffix;
            case BEFORE -> "Before " + formatYear(endYear != null ? endYear : approximateYear) + calSuffix;
            case AFTER -> "After " + formatYear(startYear != null ? startYear : approximateYear) + calSuffix;
            case RANGE -> formatYear(startYear) + " - " + formatYear(endYear) + calSuffix;
            case CENTURY -> formatYear(startYear) + " to " + formatYear(endYear) + calSuffix;
            case DECADE -> (approximateYear != null ? approximateYear : startYear) + "s" + calSuffix;
            case UNKNOWN -> "Unknown date";
        };
    }

    private String formatYear(Integer year) {
        if (year == null) {
            return "?";
        }
        return year < 0 ? Math.abs(year) + " BCE" : String.valueOf(year);
    }

    public record NormalizedTemporal(
        DatePrecision precision,
        Integer startYear,
        Integer endYear,
        Integer approximateYear,
        Double sortYear,
        CalendarSystem calendarSystem,
        String displayDate
    ) {}
}
