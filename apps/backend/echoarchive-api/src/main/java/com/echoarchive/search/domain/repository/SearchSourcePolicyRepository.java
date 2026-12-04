package com.echoarchive.search.domain.repository;

import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.model.SearchSourcePolicy;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SearchSourcePolicyRepository {

    SearchSourcePolicy saveOrUpdate(SearchSourcePolicy policy);

    Optional<SearchSourcePolicy> findBySource(KnowledgeSourceType sourceType, UUID sourceId);

    List<SearchSourcePolicy> findByOrganization(UUID organizationId);
}
