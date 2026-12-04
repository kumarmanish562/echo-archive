package com.echoarchive.search.domain.service;

import com.echoarchive.identity.domain.model.UserProfile;
import com.echoarchive.identity.domain.repository.UserProfileRepository;
import com.echoarchive.organization.domain.model.OrganizationMembership;
import com.echoarchive.organization.domain.repository.OrganizationMembershipRepository;
import com.echoarchive.search.domain.model.KnowledgeChunk;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.model.SearchIndexRepositoryException;
import com.echoarchive.search.domain.repository.SearchIndexRepository;
import com.echoarchive.search.domain.repository.SearchQueryRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Authoritative backend authorization guard for Phase 09 Search & Index Admin.
 * Never relies on frontend filtering; checks live database state so permission
 * revocation invalidates discoverability immediately.
 */
@Service
public class SearchAuthorizationService {

    private final SearchQueryRepository searchQueryRepository;
    private final SearchIndexRepository searchIndexRepository;
    private final UserProfileRepository userProfileRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final JdbcTemplate jdbcTemplate;

    public SearchAuthorizationService(
        SearchQueryRepository searchQueryRepository,
        SearchIndexRepository searchIndexRepository,
        UserProfileRepository userProfileRepository,
        OrganizationMembershipRepository membershipRepository,
        JdbcTemplate jdbcTemplate
    ) {
        this.searchQueryRepository = searchQueryRepository;
        this.searchIndexRepository = searchIndexRepository;
        this.userProfileRepository = userProfileRepository;
        this.membershipRepository = membershipRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean isPlatformAdmin(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
            .anyMatch(a -> "PLATFORM_ADMIN".equals(a.getAuthority()) || "ROLE_PLATFORM_ADMIN".equals(a.getAuthority()));
    }

    public void assertUserActive(UUID userId) {
        if (userId == null) {
            throw new AccessDeniedException("Authentication required");
        }
        Optional<UserProfile> profile = userProfileRepository.findById(userId);
        if (profile.isPresent() && (profile.get().getStatus() == UserProfile.Status.SUSPENDED
            || profile.get().getStatus() == UserProfile.Status.DEACTIVATED)) {
            throw new AccessDeniedException("Inactive or suspended user cannot access search");
        }
    }

    public KnowledgeChunk getAuthorizedChunk(UUID chunkId, UUID userId, boolean platformAdmin) {
        assertUserActive(userId);
        KnowledgeChunk chunk = searchQueryRepository.findChunkById(chunkId)
            .orElseThrow(() -> new IllegalArgumentException("Search chunk not found: " + chunkId));
        if (!searchQueryRepository.isChunkAuthorizedForUser(chunkId, userId, platformAdmin)) {
            throw new AccessDeniedException("User is not authorized to access chunk " + chunkId);
        }
        return chunk;
    }

    public List<KnowledgeChunk> getAuthorizedSourceChunks(
        KnowledgeSourceType sourceType,
        UUID sourceId,
        UUID userId,
        boolean platformAdmin
    ) {
        assertUserActive(userId);
        var activeIndex = searchIndexRepository.findActiveIndexVersion()
            .orElseThrow(() -> new SearchIndexRepositoryException("No active search index available"));
        if (!searchQueryRepository.isSourceAuthorizedForUser(sourceType, sourceId, userId, platformAdmin)) {
            throw new AccessDeniedException("User is not authorized to access source " + sourceType + ":" + sourceId);
        }
        return searchQueryRepository.findChunksBySource(sourceType, sourceId, activeIndex.id());
    }

    public void assertCanAdministerSearch(UUID userId, UUID organizationId, boolean platformAdmin) {
        assertUserActive(userId);
        if (platformAdmin) {
            return;
        }
        if (organizationId == null) {
            throw new AccessDeniedException("Platform administrator role required for global index administration");
        }
        var membership = membershipRepository.findByOrganizationIdAndUserId(organizationId, userId)
            .orElseThrow(() -> new AccessDeniedException("User is not a member of organization " + organizationId));
        if (membership.getStatus() != OrganizationMembership.Status.ACTIVE) {
            throw new AccessDeniedException("Organization membership is not active");
        }
        Integer count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*) FROM role_permissions rp
            JOIN permissions p ON p.id = rp.permission_id
            WHERE rp.role_id = ? AND p.code IN ('SEARCH_INDEX_ADMIN', 'SEARCH_POLICY_MANAGE')
            """,
            Integer.class,
            membership.getRoleId()
        );
        if (count == null || count == 0) {
            throw new AccessDeniedException("User lacks SEARCH_INDEX_ADMIN or SEARCH_POLICY_MANAGE permission");
        }
    }
}
