package com.echoarchive.discovery;

import com.echoarchive.discovery.domain.model.DiscoveryEnums.*;
import com.echoarchive.discovery.domain.model.GeographicModels.BoundingBox;
import com.echoarchive.discovery.domain.service.CoordinateAndGeometryValidator;
import com.echoarchive.discovery.domain.service.HistoricalDateService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CoordinateAndHistoricalDateTest {

    private final CoordinateAndGeometryValidator validator = new CoordinateAndGeometryValidator();
    private final HistoricalDateService dateService = new HistoricalDateService();

    @Test
    void validatesWgs84CoordinatesAndLongitudeFirstWkt() {
        assertDoesNotThrow(() -> validator.validateCoordinates(81.6296, 21.2514));
        assertEquals("POINT(81.629600 21.251400)", validator.toPointWkt(81.6296, 21.2514));

        assertThrows(IllegalArgumentException.class, () -> validator.validateCoordinates(181.0, 21.0));
        assertThrows(IllegalArgumentException.class, () -> validator.validateCoordinates(81.0, -95.0));
        assertThrows(IllegalArgumentException.class, () -> validator.validateCoordinates(Double.NaN, 21.0));
        assertThrows(IllegalArgumentException.class, () -> validator.validateCoordinates(81.0, null));
    }

    @Test
    void validatesBoundingBoxAndSplitsAntimeridian() {
        assertThrows(IllegalArgumentException.class,
            () -> validator.validateBoundingBox(80.0, 25.0, 82.0, 20.0, 360.0));

        BoundingBox crossing = validator.validateBoundingBox(170.0, -20.0, -170.0, 20.0, 360.0);
        assertTrue(crossing.crossesAntimeridian());
        List<BoundingBox> split = validator.splitAntimeridian(crossing);
        assertEquals(2, split.size());
        assertEquals(180.0, split.get(0).east());
        assertEquals(-180.0, split.get(1).west());
    }

    @Test
    void normalizesBceApproximateAndRangeDatesWithoutFabricatingExactYears() {
        var bce = dateService.normalize(
            DateType.EVENT_OCCURRED, DatePrecision.APPROXIMATE,
            null, null, null, null, -300, CalendarSystem.GREGORIAN, null
        );
        assertEquals("Around 300 BCE", bce.displayDate());
        assertEquals(-300.0, bce.sortYear());

        var unknown = dateService.normalize(
            DateType.PRACTICE_PERIOD, DatePrecision.UNKNOWN,
            null, null, null, null, null, CalendarSystem.REGIONAL_ORAL, null
        );
        assertNull(unknown.sortYear());
        assertEquals("Unknown date", unknown.displayDate());
        assertFalse(dateService.intersects(DatePrecision.UNKNOWN, null, null, null, 1800, 1950));

        var saka = dateService.normalize(
            DateType.ARTIFACT_CREATED, DatePrecision.EXACT,
            LocalDate.of(1947, 8, 15), null, 1947, null, null, CalendarSystem.SAKA, "1947 (Saka 1869)"
        );
        assertEquals(CalendarSystem.SAKA, saka.calendarSystem());
        assertEquals("1947 (Saka 1869)", saka.displayDate());
    }

    @Test
    void evaluatesIntervalOverlapAccurately() {
        assertTrue(dateService.intersects(DatePrecision.RANGE, 1820, 1880, null, 1850, 1920));
        assertFalse(dateService.intersects(DatePrecision.BEFORE, null, 1790, null, 1800, 1900));
        assertTrue(dateService.intersects(DatePrecision.AFTER, 1910, null, null, 1900, 1950));
        assertTrue(dateService.intersects(DatePrecision.APPROXIMATE, null, null, 1850, 1855, 1900));
        assertFalse(dateService.intersects(DatePrecision.APPROXIMATE, null, null, 1850, 1900, 1950));
    }
}
