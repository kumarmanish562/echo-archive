package com.echoarchive.ai.domain.port;

import com.echoarchive.ai.domain.model.Evidence;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.model.SearchMode;

import java.util.List;
import java.util.UUID;

public interface RagRetrievalPort {

    record RetrievalFilter(
        SearchMode mode,
        List<String> languages,
        List<UUID> categoryIds,
        List<UUID> collectionIds,
        List<UUID> historicalPeriodIds,
        List<KnowledgeSourceType> sourceTypes,
        UUID organizationId,
        boolean verifiedOnly
    ) {
        public static RetrievalFilter empty() {
            return new RetrievalFilter(SearchMode.HYBRID, List.of(), List.of(), List.of(), List.of(), List.of(), null, false);
        }
    }

    record RetrievalOutcome(
        List<Evidence> candidates,
        boolean restrictedSourcesFiltered
    ) {}

    RetrievalOutcome retrieve(
        List<String> queries,
        RetrievalFilter filter,
        UUID userId,
        boolean isPlatformAdmin,
        int maxCandidates
    );
}
