package com.echoarchive.discovery.domain.service;

import com.echoarchive.discovery.domain.model.GeographicModels.BoundingBox;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/**
 * Validates WGS84 coordinates (longitude first, latitude second), bounding boxes,
 * and normalizes multilingual place names without altering historical spelling.
 */
@Component
public class CoordinateAndGeometryValidator {

    public void validateCoordinates(Double longitude, Double latitude) {
        if (longitude == null && latitude == null) {
            return;
        }
        if (longitude == null || latitude == null) {
            throw new IllegalArgumentException("Both longitude and latitude must be provided together");
        }
        if (!Double.isFinite(longitude) || !Double.isFinite(latitude)) {
            throw new IllegalArgumentException("Coordinates must be finite numbers");
        }
        if (longitude < -180.0 || longitude > 180.0) {
            throw new IllegalArgumentException("Longitude must be within [-180.0, 180.0], received: " + longitude);
        }
        if (latitude < -90.0 || latitude > 90.0) {
            throw new IllegalArgumentException("Latitude must be within [-90.0, 90.0], received: " + latitude);
        }
    }

    public BoundingBox validateBoundingBox(Double west, Double south, Double east, Double north, double maxSpanDeg) {
        if (west == null || south == null || east == null || north == null) {
            return null;
        }
        validateCoordinates(west, south);
        validateCoordinates(east, north);
        if (south > north) {
            throw new IllegalArgumentException("Invalid bounding box: south cannot exceed north");
        }
        double latSpan = north - south;
        double lonSpan = east >= west ? (east - west) : ((180.0 - west) + (east + 180.0));
        if (latSpan > 180.0 || lonSpan > maxSpanDeg) {
            throw new IllegalArgumentException("Bounding box exceeds maximum allowed span");
        }
        return new BoundingBox(west, south, east, north);
    }

    /**
     * Splits antimeridian-crossing boxes into two standard PostGIS non-wrapping envelopes.
     */
    public List<BoundingBox> splitAntimeridian(BoundingBox bbox) {
        if (bbox == null) {
            return List.of();
        }
        if (!bbox.crossesAntimeridian()) {
            return List.of(bbox);
        }
        return List.of(
            new BoundingBox(bbox.west(), bbox.south(), 180.0, bbox.north()),
            new BoundingBox(-180.0, bbox.south(), bbox.east(), bbox.north())
        );
    }

    public String toPointWkt(Double longitude, Double latitude) {
        validateCoordinates(longitude, latitude);
        if (longitude == null) {
            return null;
        }
        return String.format(Locale.ROOT, "POINT(%.6f %.6f)", longitude, latitude);
    }

    public String normalizePlaceName(String raw) {
        if (raw == null) {
            return "";
        }
        String nfc = Normalizer.normalize(raw.trim(), Normalizer.Form.NFC);
        return nfc.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
