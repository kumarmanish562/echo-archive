# Architecture

Module `com.echoarchive.discovery` preserves the EchoArchive modular monolith:
- `api`: `GeographicDiscoveryController`, `RegionalDiscoveryController`, `TimelineDiscoveryController`, `CulturalRelationshipController`, `CombinedDiscoveryController`, `DiscoveryExceptionHandler` (RFC 9457).
- `domain/model` & `domain/port`: pure domain models (`GeographicLocation`, `GeographicDisplayLocation`, `GeographicRegion`, `HistoricalEvent`, `TemporalRange`, `CulturalRelationship`, `SavedDiscoveryView`) and ports (`DiscoveryRepository`, `DiscoveryAuthorizationPort`, `GeographicPrivacyService`, `DiscoveryCachePort`).
- `domain/service`: `CoordinateAndGeometryValidator`, `HistoricalDateService`, `DefaultGeographicPrivacyService`, `GeographicDiscoveryService`, `TimelineDiscoveryService`, `CulturalRelationshipService`, `CombinedDiscoveryService`.
- `infrastructure`: `JdbcDiscoveryRepository` (PostGIS `ST_MakeEnvelope`, `ST_Intersects`, `ST_SetSRID(ST_MakePoint(lon, lat), 4326)`, GiST spatial indexes), `LiveDiscoveryAuthorizationAdapter`, `InMemoryDiscoveryCache`.

Reuses `archive_records`, `collections`, `historical_periods`, `organization_memberships`, `collection_permissions`, `audit_logs`, and optional `HybridSearchService` query scoping without duplicating archive tables or introducing microservices.
