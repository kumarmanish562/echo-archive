package com.echoarchive.ai.infrastructure.persistence;

import com.echoarchive.ai.config.AiProperties;
import com.echoarchive.ai.domain.model.Evidence;
import com.echoarchive.ai.domain.port.AiAuthorizationPort;
import com.echoarchive.organization.domain.model.OrganizationMembership;
import com.echoarchive.organization.domain.repository.OrganizationMembershipRepository;
import com.echoarchive.search.domain.model.KnowledgeChunk;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.service.SearchAuthorizationService;
import com.echoarchive.search.infrastructure.persistence.JdbcSearchQueryRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class LiveAiAuthorizationAdapter implements AiAuthorizationPort {

    private final SearchAuthorizationService searchAuthorizationService;
    private final JdbcSearchQueryRepository searchQueryRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final JdbcTemplate jdbcTemplate;
    private final AiProperties properties;

    public LiveAiAuthorizationAdapter(
        SearchAuthorizationService searchAuthorizationService,
        JdbcSearchQueryRepository searchQueryRepository,
        OrganizationMembershipRepository membershipRepository,
        JdbcTemplate jdbcTemplate,
        AiProperties properties
    ) {
        this.searchAuthorizationService = searchAuthorizationService;
        this.searchQueryRepository = searchQueryRepository;
        this.membershipRepository = membershipRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.properties = properties;
    }

    @Override
    public boolean isPlatformAdmin(Authentication authentication) {
        return searchAuthorizationService.isPlatformAdmin(authentication);
    }

    @Override
    public void assertUserActive(UUID userId) {
        searchAuthorizationService.assertUserActive(userId);
    }

    @Override
    public boolean hasAiPermissionForOrganization(UUID userId, UUID organizationId, boolean isPlatformAdmin) {
        assertUserActive(userId);
        if (isPlatformAdmin || organizationId == null) {
            return true;
        }
        return membershipRepository.findByOrganizationIdAndUserId(organizationId, userId)
            .map(m -> m.getStatus() == OrganizationMembership.Status.ACTIVE)
            .orElse(false);
    }

    @Override
    public void assertCanAdministerAi(UUID userId, UUID organizationId, boolean isPlatformAdmin) {
        assertUserActive(userId);
        if (isPlatformAdmin) {
            return;
        }
        if (organizationId == null) {
            throw new AccessDeniedException("Platform administrator role required for global AI administration");
        }
        var membership = membershipRepository.findByOrganizationIdAndUserId(organizationId, userId)
            .orElseThrow(() -> new AccessDeniedException("User lacks membership in organization " + organizationId));
        if (membership.getStatus() != OrganizationMembership.Status.ACTIVE) {
            throw new AccessDeniedException("Organization membership is not active");
        }
        Integer count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*) FROM role_permissions rp
            JOIN permissions p ON p.id = rp.permission_id
            WHERE rp.role_id = ? AND p.code IN ('AI_ADMIN_VIEW', 'AI_EVALUATE', 'SEARCH_INDEX_ADMIN')
            """,
            Integer.class,
            membership.getRoleId()
        );
        if (count == null || count == 0) {
            throw new AccessDeniedException("User lacks AI administration permission");
        }
    }

    @Override
    public boolean isEvidencePermittedForAi(Evidence evidence, UUID userId, boolean isPlatformAdmin) {
        if (evidence == null || evidence.sourceType() == null || evidence.sourceId() == null) {
            return false;
        }
        if (evidence.chunkId() != null) {
            boolean chunkPermitted = searchQueryRepository.isChunkAuthorizedForUser(evidence.chunkId(), userId, isPlatformAdmin);
            if (!chunkPermitted) {
                return false;
            }
        } else if (!searchQueryRepository.isSourceAuthorizedForUser(evidence.sourceType(), evidence.sourceId(), userId, isPlatformAdmin)) {
            return false;
        }

        // Revalidate explicit AI policy rules: never auto-treat public visibility as AI opt-in when strict opt-in enabled
        List<MapRow> policies = jdbcTemplate.query(
            """
            SELECT ai_indexing_allowed, cultural_sensitivity FROM search_source_policies
            WHERE source_type = ? AND source_id = ?
            """,
            (rs, rn) -> new MapRow(
                rs.getBoolean("ai_indexing_allowed"),
                rs.getString("cultural_sensitivity")
            ),
            evidence.sourceType().name(),
            evidence.sourceId()
        );
        if (policies.isEmpty()) {
            return !properties.isRequireExplicitAiOptInForPublic();
        }
        MapRow policy = policies.get(0);
        if (!policy.aiAllowed()) {
            return false;
        }
        return !"SACRED_RESTRICTED".equalsIgnoreCase(policy.sensitivity())
            && !"CONFIDENTIAL".equalsIgnoreCase(policy.sensitivity());
    }

    @Override
    public List<KnowledgeChunk> revalidateAndFetchSourceChunks(
        KnowledgeSourceType sourceType,
        UUID sourceId,
        UUID userId,
        boolean isPlatformAdmin
    ) {
        return searchAuthorizationService.getAuthorizedSourceChunks(sourceType, sourceId, userId, isPlatformAdmin);
    }

    private record MapRow(boolean aiAllowed, String sensitivity) {}
}
