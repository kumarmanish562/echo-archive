# Phase 09 Security, Permissions & Cultural Rights Policies

## Defense-in-Depth Enforcement

1. **Pre-Indexing Eligibility Gate (`IndexingEligibilityService`):**
   - Excludes `DRAFT`, `SUBMITTED`, `IN_REVIEW`, `REJECTED`, `ARCHIVED`, and `DELETED` materials.
   - Excludes `PRIVATE` or confidential records and unapproved transcriptions/translations/terminology.
   - Blocks sources with `search_source_policies.ai_indexing_allowed = false` or `cultural_sensitivity IN ('SACRED_RESTRICTED', 'CONFIDENTIAL')` before text normalization or embedding generation.
   - Prevents `RESTRICTED` cultural material from entering a `public_search_allowed = true` index.

2. **Query-Time SQL Authorization (`SearchPermissionSqlHelper`):**
   - Frontend never filters restricted search results.
   - Every keyword, semantic, and direct chunk/source lookup joins live `search_source_policies`, `collections`, `archive_records`, `organization_memberships`, `roles`, and `collection_permissions`.
   - **Immediate Revocation:** Removing a user from an organization, changing a record/collection to `RESTRICTED`, archiving a record, or disabling `ai_indexing_allowed` revokes search discoverability and direct `/chunks/{chunkId}` / `/sources/{type}/{id}` access immediately—even before async vector deletion finishes.

3. **Administration RBAC:**
   - `/api/v1/search/admin/**` requires `PLATFORM_ADMIN` (for global operations) or an active organization role holding `SEARCH_INDEX_ADMIN` or `SEARCH_POLICY_MANAGE` (`OWNER`, `ORG_ADMIN`, `ARCHIVE_MANAGER`).
