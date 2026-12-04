package com.echoarchive.search.infrastructure.persistence;

import java.util.List;
import java.util.UUID;

/**
 * Shared live authorization SQL predicate for PostgreSQL search and direct-chunk retrieval.
 * Enforces organization membership, collection permissions, record visibility/status,
 * and AI/cultural-rights policy at query execution time.
 */
public final class SearchPermissionSqlHelper {

    private SearchPermissionSqlHelper() {}

    /**
     * Appends live authorization checks referencing:
     * - kc (knowledge_chunks)
     * - ssp (search_source_policies)
     * - col (collections)
     * - ar (archive_records)
     */
    public static String liveAuthorizationPredicate(UUID userId, boolean isPlatformAdmin, List<Object> params) {
        StringBuilder sql = new StringBuilder();
        // Policy and cultural-rights guard always runs first
        sql.append("""
             AND (ssp.id IS NULL OR (
                 ssp.ai_indexing_allowed = TRUE
                 AND ssp.cultural_sensitivity NOT IN ('SACRED_RESTRICTED', 'CONFIDENTIAL')
             ))
             AND (col.id IS NULL OR col.status NOT IN ('DELETED', 'ARCHIVED'))
             AND (ar.id IS NULL OR ar.status = 'PUBLISHED')
            """);

        if (isPlatformAdmin) {
            return sql.toString();
        }

        if (userId == null) {
            sql.append("""
                 AND (ssp.id IS NULL OR ssp.public_search_allowed = TRUE)
                 AND COALESCE(ar.visibility, 'PUBLIC') = 'PUBLIC'
                 AND COALESCE(col.visibility, 'PUBLIC') = 'PUBLIC'
                 AND (ssp.id IS NULL OR ssp.cultural_sensitivity = 'STANDARD')
                """);
            return sql.toString();
        }

        sql.append("""
             AND (
                 (
                     COALESCE(ar.visibility, 'PUBLIC') = 'PUBLIC'
                     AND COALESCE(col.visibility, 'PUBLIC') = 'PUBLIC'
                     AND (ssp.id IS NULL OR (ssp.public_search_allowed = TRUE AND ssp.cultural_sensitivity = 'STANDARD'))
                 )
                 OR (
                     COALESCE(ar.visibility, 'ORGANIZATION') = 'ORGANIZATION'
                     AND COALESCE(col.visibility, 'ORGANIZATION') IN ('PUBLIC', 'ORGANIZATION')
                     AND (ssp.id IS NULL OR ssp.cultural_sensitivity IN ('STANDARD', 'COMMUNITY_ONLY'))
                     AND EXISTS (
                         SELECT 1 FROM organization_memberships om
                         WHERE om.organization_id = kc.organization_id
                           AND om.user_id = ?
                           AND om.status = 'ACTIVE'
                     )
                 )
                 OR (
                     (
                         EXISTS (
                             SELECT 1 FROM organization_memberships om
                             JOIN roles r ON r.id = om.role_id
                             WHERE om.organization_id = kc.organization_id
                               AND om.user_id = ?
                               AND om.status = 'ACTIVE'
                               AND r.code IN ('OWNER', 'ORG_ADMIN', 'ARCHIVE_MANAGER')
                         )
                         OR EXISTS (
                             SELECT 1 FROM collection_permissions cp
                             WHERE cp.collection_id = kc.collection_id
                               AND cp.principal_type = 'USER'
                               AND cp.principal_id = ?
                               AND cp.permission IN ('COLLECTION_VIEW', 'COLLECTION_UPDATE', 'COLLECTION_REVIEW_RECORD')
                         )
                     )
                 )
             )
            """);
        params.add(userId);
        params.add(userId);
        params.add(userId);
        return sql.toString();
    }
}
