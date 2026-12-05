package com.echoarchive.ai.domain.port;

import com.echoarchive.ai.domain.model.Evidence;
import com.echoarchive.search.domain.model.KnowledgeChunk;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.UUID;

/**
 * Authoritative live permission boundary for AI conversations, evidence selection, and citation resolution.
 */
public interface AiAuthorizationPort {

    boolean isPlatformAdmin(Authentication authentication);

    void assertUserActive(UUID userId);

    boolean hasAiPermissionForOrganization(UUID userId, UUID organizationId, boolean isPlatformAdmin);

    void assertCanAdministerAi(UUID userId, UUID organizationId, boolean isPlatformAdmin);

    boolean isEvidencePermittedForAi(Evidence evidence, UUID userId, boolean isPlatformAdmin);

    List<KnowledgeChunk> revalidateAndFetchSourceChunks(
        KnowledgeSourceType sourceType,
        UUID sourceId,
        UUID userId,
        boolean isPlatformAdmin
    );
}
