package com.echoarchive.discovery.domain.service;

import com.echoarchive.discovery.config.DiscoveryProperties;
import com.echoarchive.discovery.domain.model.DiscoveryEnums.GeneralizationLevel;
import com.echoarchive.discovery.domain.model.DiscoveryEnums.GeographicPrecision;
import com.echoarchive.discovery.domain.model.DiscoveryEnums.LocationVisibility;
import com.echoarchive.discovery.domain.model.GeographicModels.*;
import com.echoarchive.discovery.domain.port.GeographicPrivacyService;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Authoritative backend geographic privacy transformation engine.
 * Guarantees sensitive cultural locations (sacred, ceremonial, protected, private) never
 * leak exact coordinates to unauthorized viewers via deliberate generalization or redaction.
 */
@Service
public class DefaultGeographicPrivacyService implements GeographicPrivacyService {

    private final DiscoveryProperties properties;

    public DefaultGeographicPrivacyService(DiscoveryProperties properties) {
        this.properties = properties;
    }

    @Override
    public GeographicDisplayLocation resolveForViewer(
        GeographicLocation location,
        GeographicDisclosurePolicy policy,
        ViewerContext viewer,
        UUIDCollectionContext collectionContext
    ) {
        if (location == null) {
            return null;
        }
        LocationVisibility defaultVisibility = parseDefaultVisibility();
        LocationVisibility visibility = policy != null && policy.visibility() != null
            ? policy.visibility()
            : defaultVisibility;

        boolean hasGovernance = collectionContext != null && viewer != null && (
            viewer.hasGovernanceFor(collectionContext.organizationId())
                || collectionContext.explicitCollectionAccess()
        );
        boolean isMember = collectionContext != null && viewer != null && (
            viewer.isMemberOf(collectionContext.organizationId()) || hasGovernance
        );

        if (visibility == LocationVisibility.HIDDEN) {
            return redactedLocation(location, LocationVisibility.HIDDEN,
                "Location is hidden from map discovery by cultural governance policy.");
        }

        if (visibility == LocationVisibility.RESTRICTED) {
            if (!hasGovernance) {
                return redactedLocation(location, LocationVisibility.RESTRICTED,
                    "Exact location is restricted to authorized stewards.");
            }
            return exactOrCurrentLocation(location, LocationVisibility.RESTRICTED,
                "Restricted location visible under authorized stewardship access.");
        }

        if (visibility == LocationVisibility.ORGANIZATION_ONLY) {
            if (!isMember) {
                return redactedLocation(location, LocationVisibility.ORGANIZATION_ONLY,
                    "Location restricted to active organization members.");
            }
            if (policy != null && policy.generalizationLevel() != null
                && policy.generalizationLevel() != GeneralizationLevel.NONE && !hasGovernance) {
                return generalizedLocation(location, LocationVisibility.ORGANIZATION_ONLY, policy.generalizationLevel(),
                    "Organization location generalized to " + policy.generalizationLevel() + ".");
            }
            return exactOrCurrentLocation(location, LocationVisibility.ORGANIZATION_ONLY, null);
        }

        if (visibility == LocationVisibility.PUBLIC_APPROXIMATE) {
            GeneralizationLevel level = policy != null && policy.generalizationLevel() != null
                && policy.generalizationLevel() != GeneralizationLevel.NONE
                ? policy.generalizationLevel()
                : GeneralizationLevel.DISTRICT;
            return generalizedLocation(location, LocationVisibility.PUBLIC_APPROXIMATE, level,
                "Approximate public region displayed; exact coordinates protected.");
        }

        // PUBLIC_EXACT requires explicit approval timestamp and active (unexpired) policy
        if (policy == null || !policy.isApprovedAndActive(Instant.now())) {
            if (hasGovernance) {
                return exactOrCurrentLocation(location, LocationVisibility.RESTRICTED,
                    "Pending disclosure approval; visible only to stewards.");
            }
            return redactedLocation(location, LocationVisibility.RESTRICTED,
                "Public disclosure not yet approved or policy expired.");
        }

        return exactOrCurrentLocation(location, LocationVisibility.PUBLIC_EXACT, null);
    }

    private GeographicDisplayLocation exactOrCurrentLocation(
        GeographicLocation location,
        LocationVisibility visibility,
        String notice
    ) {
        Double lon = location.longitude();
        Double lat = location.latitude();
        boolean hasCoords = lon != null && lat != null && location.precision() != GeographicPrecision.UNKNOWN;
        return new GeographicDisplayLocation(
            location.id(),
            location.name(),
            location.alternateNames() != null ? location.alternateNames() : List.of(),
            location.countryCode(),
            location.administrativeLevel1(),
            location.administrativeLevel2(),
            location.locality(),
            visibility,
            location.precision() != null ? location.precision() : GeographicPrecision.UNKNOWN,
            hasCoords,
            false,
            false,
            hasCoords ? lon : null,
            hasCoords ? lat : null,
            hasCoords ? "Point" : null,
            hasCoords ? List.of(lon, lat) : null,
            notice
        );
    }

    /**
     * Deliberate deterministic coordinate generalization (prefers pre-approved public_display_geometry,
     * otherwise snaps to deterministic grid cells sized by administrative level — never random noise).
     */
    private GeographicDisplayLocation generalizedLocation(
        GeographicLocation location,
        LocationVisibility visibility,
        GeneralizationLevel level,
        String notice
    ) {
        Double genLon = location.publicLongitude();
        Double genLat = location.publicLatitude();
        if (genLon == null || genLat == null) {
            if (location.longitude() != null && location.latitude() != null) {
                double step = gridResolutionDegrees(level);
                genLon = snapCenter(location.longitude(), step);
                genLat = snapCenter(location.latitude(), step);
            }
        }
        GeographicPrecision displayPrecision = switch (level) {
            case LOCALITY -> GeographicPrecision.LOCALITY;
            case DISTRICT, NONE -> GeographicPrecision.DISTRICT;
            case STATE -> GeographicPrecision.STATE;
            case REGION -> GeographicPrecision.REGION;
            case COUNTRY -> GeographicPrecision.COUNTRY;
        };
        boolean visible = genLon != null && genLat != null;
        String safeName = switch (level) {
            case COUNTRY -> nonEmptyOrDefault(location.countryCode(), "Protected Country Region");
            case STATE, REGION -> nonEmptyOrDefault(location.administrativeLevel1(),
                nonEmptyOrDefault(location.countryCode(), "Protected Region"));
            default -> nonEmptyOrDefault(location.administrativeLevel2(),
                nonEmptyOrDefault(location.administrativeLevel1(), location.name()));
        };

        return new GeographicDisplayLocation(
            location.id(),
            safeName,
            List.of(),
            location.countryCode(),
            location.administrativeLevel1(),
            level == GeneralizationLevel.STATE || level == GeneralizationLevel.REGION || level == GeneralizationLevel.COUNTRY
                ? null
                : location.administrativeLevel2(),
            null, // omit village/locality name when generalized for cultural sensitivity
            visibility,
            displayPrecision,
            visible,
            true,
            false,
            genLon,
            genLat,
            visible ? "Point" : null,
            visible ? List.of(genLon, genLat) : null,
            notice
        );
    }

    private GeographicDisplayLocation redactedLocation(
        GeographicLocation location,
        LocationVisibility visibility,
        String notice
    ) {
        return new GeographicDisplayLocation(
            location.id(),
            nonEmptyOrDefault(location.administrativeLevel1(), "Protected Cultural Location"),
            List.of(),
            location.countryCode(),
            location.administrativeLevel1(),
            null,
            null,
            visibility,
            GeographicPrecision.UNKNOWN,
            false,
            false,
            true,
            null,
            null,
            null,
            null,
            notice
        );
    }

    private double gridResolutionDegrees(GeneralizationLevel level) {
        return switch (level) {
            case LOCALITY -> 0.1;
            case DISTRICT -> 0.5;
            case STATE, REGION -> 1.5;
            case COUNTRY -> 4.0;
            case NONE -> 0.5;
        };
    }

    private double snapCenter(double coordinate, double step) {
        double bucket = Math.floor(coordinate / step);
        return Math.round(((bucket + 0.5) * step) * 10000.0) / 10000.0;
    }

    private String nonEmptyOrDefault(String value, String fallback) {
        return value != null && !value.isBlank() ? value : fallback;
    }

    private LocationVisibility parseDefaultVisibility() {
        try {
            return LocationVisibility.valueOf(properties.getPrivacy().getPublicDefault());
        } catch (Exception ex) {
            return LocationVisibility.RESTRICTED;
        }
    }
}
