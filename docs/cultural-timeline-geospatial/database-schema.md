# Database Schema (`V28`–`V29`)

- `V28__create_discovery_tables.sql`: Enables `postgis` and creates:
  - `geographic_locations` (authoritative WGS84 `geometry(Geometry, 4326)` + separate generalized `public_display_geometry`, GiST spatial indexes, alternate names GIN index)
  - `geographic_regions` (hierarchical country/state/district/locality/historical regions with `valid_from_year`/`valid_to_year` and boundary polygons)
  - `geographic_name_variants` (historical, alternate, endonym, and modern place names)
  - `geographic_disclosure_policies` (`PUBLIC_EXACT`, `PUBLIC_APPROXIMATE`, `ORGANIZATION_ONLY`, `RESTRICTED`, `HIDDEN`; collection > organization > location precedence)
  - `archive_geographic_associations` (multiple typed associations per archive record with `original_place_name`, source evidence, verification status, version tracking)
  - `historical_events` & `archive_temporal_associations` (multi-type dates, precision, normalized `sort_year`, negative BCE convention, calendar systems, uncertainty explanations)
  - `cultural_relationships` & `cultural_relationship_evidence`
  - `discovery_saved_views` & `discovery_usage_events`
- `V29__add_discovery_permissions.sql`: Adds `discovery.*` RBAC permissions across platform and organization roles.
