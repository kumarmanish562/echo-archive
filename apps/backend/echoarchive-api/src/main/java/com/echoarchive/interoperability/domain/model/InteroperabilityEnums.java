package com.echoarchive.interoperability.domain.model;

public final class InteroperabilityEnums {

    private InteroperabilityEnums() {}

    public enum InstitutionType {
        UNIVERSITY,
        MUSEUM,
        LIBRARY,
        CULTURAL_ORGANIZATION,
        RESEARCH_INSTITUTE,
        GOVERNMENT_ARCHIVE,
        COMMUNITY_ARCHIVE,
        HISTORICAL_SOCIETY,
        OTHER
    }

    public enum RepositoryProtocol {
        OAI_PMH,
        IIIF,
        REST_API,
        JSON_LD,
        MANUAL_REFERENCE
    }

    public enum AuthenticationType {
        NONE,
        API_KEY,
        BEARER_TOKEN,
        BASIC_AUTH,
        OAUTH2_CLIENT
    }

    public enum SyncFrequency {
        MANUAL,
        HOURLY,
        DAILY,
        WEEKLY
    }

    public enum ConnectionHealthStatus {
        UNKNOWN,
        HEALTHY,
        DEGRADED,
        UNHEALTHY,
        DISABLED
    }

    public enum MetadataFormat {
        OAI_DC,
        JSON_LD,
        IIIF_PRESENTATION,
        GENERIC_JSON
    }

    public enum HarvestJobStatus {
        QUEUED,
        RUNNING,
        COMPLETED,
        PARTIAL,
        FAILED,
        CANCELLED
    }

    public enum ExternalRecordStatus {
        DISCOVERED,
        PREVIEWED,
        VALIDATION_FAILED,
        READY_FOR_IMPORT,
        PENDING_REVIEW,
        IMPORTED,
        SKIPPED,
        REJECTED,
        FAILED,
        DELETED_AT_SOURCE
    }

    public enum ReferenceType {
        RELATED_SOURCE,
        ORIGINAL_SOURCE,
        DIGITAL_SURROGATE,
        SUPPLEMENTARY_DOCUMENT,
        EXTERNAL_RESEARCH,
        RELATED_COLLECTION
    }

    public enum ReferenceAccessStatus {
        PUBLIC,
        RESTRICTED,
        ORGANIZATION_ONLY
    }

    public enum SyncMode {
        MANUAL,
        SCHEDULED,
        INCREMENTAL,
        FULL_REHARVEST,
        METADATA_ONLY
    }

    public enum SyncJobStatus {
        RUNNING,
        COMPLETED,
        CONFLICTS_PENDING,
        FAILED
    }

    public enum SyncResolutionStatus {
        APPLIED,
        CONFLICT_PENDING_REVIEW,
        KEPT_INTERNAL,
        ACCEPTED_EXTERNAL
    }

    public enum ExportFormat {
        DUBLIN_CORE_XML,
        CSV,
        JSON,
        JSON_LD
    }

    public enum ExportStatus {
        QUEUED,
        RUNNING,
        COMPLETED,
        FAILED,
        EXPIRED
    }
}
