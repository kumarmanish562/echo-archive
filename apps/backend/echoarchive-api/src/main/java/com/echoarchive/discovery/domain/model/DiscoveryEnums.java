package com.echoarchive.discovery.domain.model;

/**
 * Canonical domain enumerations and exceptions for Cultural Timeline & Geospatial Discovery.
 */
public final class DiscoveryEnums {

    private DiscoveryEnums() {}

    public enum GeographicAssociationType {
        ORIGIN,
        PLACE_OF_CREATION,
        PLACE_OF_DISCOVERY,
        PLACE_OF_PRESERVATION,
        DOCUMENTED_PRACTICE,
        COMMUNITY_ASSOCIATION,
        EVENT_LOCATION,
        MIGRATION_ROUTE,
        REGIONAL_ASSOCIATION,
        UNKNOWN
    }

    public enum GeographicPrecision {
        EXACT_POINT,
        APPROXIMATE_POINT,
        LOCALITY,
        DISTRICT,
        STATE,
        REGION,
        COUNTRY,
        AREA,
        UNKNOWN
    }

    public enum LocationVisibility {
        PUBLIC_EXACT,
        PUBLIC_APPROXIMATE,
        ORGANIZATION_ONLY,
        RESTRICTED,
        HIDDEN
    }

    public enum GeneralizationLevel {
        NONE,
        LOCALITY,
        DISTRICT,
        STATE,
        REGION,
        COUNTRY
    }

    public enum RegionType {
        COUNTRY,
        STATE,
        DISTRICT,
        SUBDISTRICT,
        LOCALITY,
        HISTORICAL_REGION,
        CULTURAL_ZONE
    }

    public enum NameVariantType {
        HISTORICAL,
        ALTERNATE,
        ENDONYM,
        MODERN_ADMIN,
        ORAL_TRADITION
    }

    public enum DateType {
        EVENT_OCCURRED,
        ARTIFACT_CREATED,
        PRACTICE_PERIOD,
        SOURCE_RECORDED,
        SOURCE_PUBLISHED,
        ARCHIVE_DIGITIZED,
        DATE_DOCUMENTED
    }

    public enum DatePrecision {
        EXACT,
        APPROXIMATE,
        BEFORE,
        AFTER,
        RANGE,
        CENTURY,
        DECADE,
        UNKNOWN
    }

    public enum CalendarSystem {
        GREGORIAN,
        JULIAN,
        SAKA,
        VIKRAM_SAMVAT,
        HIJRI,
        REGIONAL_ORAL,
        UNKNOWN
    }

    public enum ReviewStatus {
        UNREVIEWED,
        UNDER_REVIEW,
        SUPPORTED,
        PARTIALLY_SUPPORTED,
        CONFLICTING,
        REJECTED
    }

    public enum CulturalRelationshipType {
        PRACTICED_IN,
        ORIGINATED_IN,
        DOCUMENTED_IN,
        MIGRATED_FROM,
        MIGRATED_TO,
        CREATED_IN,
        PRESERVED_IN,
        ASSOCIATED_WITH,
        INFLUENCED_BY,
        CONTEMPORARY_VARIANT_OF
    }

    public static class DiscoveryNotFoundException extends RuntimeException {
        public DiscoveryNotFoundException(String message) {
            super(message);
        }
    }

    public static class DiscoveryConflictException extends RuntimeException {
        public DiscoveryConflictException(String message) {
            super(message);
        }
    }
}
