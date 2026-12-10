# Institutional Collaboration, Interoperability & External Integrations

## Overview
EchoArchive's interoperability module (`com.echoarchive.interoperability`) enables universities, museums, libraries, and community archives to exchange cultural heritage metadata safely while preserving provenance, institutional attribution, rights, dialect identity, and editorial control.

## Supported Standards & Protocols
- **OAI-PMH 2.0 (`OaiPmhRepositoryAdapter`)**: `Identify`, `ListMetadataFormats`, `ListSets`, `ListRecords`, `<resumptionToken>` pagination with saved checkpoints, and `status="deleted"` handling.
- **IIIF Presentation API v2.1 / v3.0 (`IiifRepositoryAdapter`)**: Manifest validation, attribution & rights extraction, canvas navigation without automatic copying of external media.
- **Dublin Core (`oai_dc`)**, **JSON (`echoarchive.metadata.v1`)**, **JSON-LD (`echoarchive.jsonld.v1`)**, and formula-safe **CSV** serialization (`MetadataExportService`).

## Security & Governance Controls
1. **SSRF Protection (`SsrfProtectedHttpClient`)**: Scheme enforcement (HTTPS default; local HTTP mock repositories allowed only when explicitly opt-in on connection and server config), pre-connect DNS resolution blocking loopback/private/link-local/CGNAT/ULA ranges, per-hop redirect validation (`Redirect.NEVER`), timeouts, and bounded response reading.
2. **XXE Prevention (`SecureXmlParser`)**: Disables DOCTYPE declarations and external entity expansion.
3. **Credential Vault (`AesCredentialCipher`)**: Encrypts connection credentials using AES-256-GCM at rest (`integration_credentials`) and masks credentials in all API responses and audit entries. Scoped institutional API keys (`integration_api_keys`) store SHA-256 hashes only.
4. **Controlled Import & Synchronization**: Harvested items are preserved verbatim (`external_metadata_records`) with unknown fields retained, previewed with duplicate detection (`ImportPreview`), reviewed into `DRAFT` `archive_records` (never auto-published), and synchronized via conflict detection (`CONFLICT_PENDING_REVIEW`) so external updates cannot silently overwrite internally authored EchoArchive fields.

## Migrations, Contracts & UI Routes
- **Migrations**: `V34__create_interoperability_tables.sql`, `V35__add_interoperability_permissions.sql`.
- **Contracts**: [interoperability-api.yaml](../../contracts/openapi/interoperability-api.yaml) and [interoperability-events.json](../../contracts/events/interoperability-events.json).
- **Web Routes**: `/integrations`, `/integrations/imports`, `/integrations/exports`, `/integrations/iiif`.
- **Mobile Screens**: `InteroperabilityHome`, `IiifViewer`.
