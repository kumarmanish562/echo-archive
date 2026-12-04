package com.echoarchive.search;

import com.echoarchive.search.domain.model.*;
import com.echoarchive.search.domain.port.EmbeddingProvider;
import com.echoarchive.search.domain.service.*;
import com.echoarchive.search.infrastructure.embedding.EmbeddingProperties;
import com.echoarchive.search.infrastructure.embedding.EmbeddingProviderRegistry;
import com.echoarchive.search.infrastructure.embedding.LocalFeatureHashEmbeddingProvider;
import com.echoarchive.search.infrastructure.persistence.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Full PostgreSQL + pgvector HNSW + FTS + live permission revocation integration test.
 * Executes automatically whenever Docker is available on the host.
 */
@EnabledIf("isDockerAvailable")
class PgVectorSearchIntegrationTest {

    static boolean isDockerAvailable() {
        try {
            return DockerClientFactory.instance().isDockerAvailable();
        } catch (Throwable t) {
            return false;
        }
    }

    @Test
    void endToEndPgVectorHybridSearchWithTenantIsolationAndImmediateRevocation() throws Exception {
        try (PostgreSQLContainer<?> pg = new PostgreSQLContainer<>(
            DockerImageName.parse("pgvector/pgvector:pg15").asCompatibleSubstituteFor("postgres")
        )) {
            pg.start();
            var ds = new DriverManagerDataSource(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword());
            JdbcTemplate jdbc = new JdbcTemplate(ds);

            // Minimal prerequisite tables matching V001-V18 + Phase 09 V20-V22
            jdbc.execute("CREATE EXTENSION IF NOT EXISTS vector;");
            jdbc.execute("CREATE EXTENSION IF NOT EXISTS pg_trgm;");
            jdbc.execute("CREATE TABLE users (id UUID PRIMARY KEY, email VARCHAR(255), status VARCHAR(30));");
            jdbc.execute("CREATE TABLE roles (id UUID PRIMARY KEY, code VARCHAR(50) UNIQUE);");
            jdbc.execute("CREATE TABLE permissions (id UUID PRIMARY KEY, name VARCHAR(100), code VARCHAR(50) UNIQUE, description TEXT, created_at TIMESTAMPTZ DEFAULT NOW());");
            jdbc.execute("CREATE TABLE role_permissions (id UUID PRIMARY KEY DEFAULT gen_random_uuid(), role_id UUID, permission_id UUID, created_at TIMESTAMPTZ DEFAULT NOW(), UNIQUE(role_id, permission_id));");
            jdbc.execute("CREATE TABLE organizations (id UUID PRIMARY KEY, name VARCHAR(200));");
            jdbc.execute("CREATE TABLE organization_memberships (id UUID PRIMARY KEY, organization_id UUID, user_id UUID, role_id UUID, status VARCHAR(30));");
            jdbc.execute("CREATE TABLE collections (id UUID PRIMARY KEY, organization_id UUID, name VARCHAR(200), visibility VARCHAR(30), status VARCHAR(30));");
            jdbc.execute("CREATE TABLE collection_permissions (id UUID PRIMARY KEY, collection_id UUID, principal_type VARCHAR(30), principal_id UUID, permission VARCHAR(60));");
            jdbc.execute("CREATE TABLE archive_categories (id UUID PRIMARY KEY, code VARCHAR(50));");
            jdbc.execute("CREATE TABLE archive_records (id UUID PRIMARY KEY, organization_id UUID, collection_id UUID, category_id UUID, title VARCHAR(300), visibility VARCHAR(30), status VARCHAR(30));");

            String v20 = new String(getClass().getResourceAsStream("/db/migration/V20__create_search_index_tables.sql").readAllBytes());
            String v21 = new String(getClass().getResourceAsStream("/db/migration/V21__create_search_indexing_jobs_and_metrics.sql").readAllBytes());
            jdbc.execute(v20);
            jdbc.execute(v21);

            UUID orgA = UUID.randomUUID();
            UUID orgB = UUID.randomUUID();
            UUID userA = UUID.randomUUID();
            UUID userB = UUID.randomUUID();
            UUID roleResearcher = UUID.randomUUID();
            UUID colPublic = UUID.randomUUID();
            UUID colOrgA = UUID.randomUUID();
            UUID catId = UUID.randomUUID();

            jdbc.update("INSERT INTO users VALUES (?, 'a@test.org', 'ACTIVE'), (?, 'b@test.org', 'ACTIVE')", userA, userB);
            jdbc.update("INSERT INTO roles VALUES (?, 'RESEARCHER')", roleResearcher);
            jdbc.update("INSERT INTO organizations VALUES (?, 'Org A'), (?, 'Org B')", orgA, orgB);
            jdbc.update("INSERT INTO organization_memberships VALUES (?, ?, ?, ?, 'ACTIVE')", UUID.randomUUID(), orgA, userA, roleResearcher);
            jdbc.update("INSERT INTO organization_memberships VALUES (?, ?, ?, ?, 'ACTIVE')", UUID.randomUUID(), orgB, userB, roleResearcher);
            jdbc.update("INSERT INTO collections VALUES (?, ?, 'Public Col', 'PUBLIC', 'ACTIVE'), (?, ?, 'Org A Internal', 'ORGANIZATION', 'ACTIVE')", colPublic, orgA, colOrgA, orgA);
            jdbc.update("INSERT INTO archive_categories VALUES (?, 'ORAL_HISTORY')", catId);

            UUID recPublic = UUID.randomUUID();
            UUID recOrgOnly = UUID.randomUUID();
            jdbc.update("INSERT INTO archive_records VALUES (?, ?, ?, ?, 'Public Bastar Dhokra', 'PUBLIC', 'PUBLISHED')", recPublic, orgA, colPublic, catId);
            jdbc.update("INSERT INTO archive_records VALUES (?, ?, ?, ?, 'Confidential Org A Ritual', 'ORGANIZATION', 'PUBLISHED')", recOrgOnly, orgA, colOrgA, catId);

            ObjectMapper om = new ObjectMapper();
            JdbcSearchIndexRepository indexRepo = new JdbcSearchIndexRepository(jdbc, om);
            JdbcSearchQueryRepository queryRepo = new JdbcSearchQueryRepository(jdbc, om);
            JdbcSearchSourcePolicyRepository policyRepo = new JdbcSearchSourcePolicyRepository(jdbc);

            UnicodeTextNormalizer normalizer = new UnicodeTextNormalizer();
            SourceAwareSemanticChunker chunker = new SourceAwareSemanticChunker(normalizer);
            EmbeddingProperties props = new EmbeddingProperties();
            props.setActiveProvider("feature-hash-local");
            EmbeddingProvider provider = new LocalFeatureHashEmbeddingProvider(props);
            EmbeddingProviderRegistry registry = new EmbeddingProviderRegistry(List.of(provider), props);

            IndexVersion v1 = indexRepo.createIndexVersion(new IndexVersion(
                null, 1, "pgvector-v1", normalizer.version(), chunker.version(),
                provider.providerId(), provider.modelName(), provider.modelVersion(), provider.dimension(),
                IndexVersionStatus.BUILDING, 0, 0, Map.of(), userA, Instant.now(), null, null, null
            ));

            KnowledgePipelineService pipeline = new KnowledgePipelineService(
                new IndexingEligibilityService(), normalizer, chunker, registry, indexRepo, policyRepo
            );

            KnowledgeDocument docPub = new KnowledgeDocument(
                null, v1.id(), KnowledgeSourceType.ARCHIVE_DESCRIPTION, recPublic, 1,
                recPublic, colPublic, orgA, catId, "en", "Public Bastar Dhokra", "Public Bastar Dhokra",
                "Bell metal lost wax casting craft of Bastar artisans.", "Bell metal lost wax casting craft of Bastar artisans.",
                "h1", normalizer.version(), "PUBLIC", "PUBLISHED", KnowledgeDocument.EligibilityStatus.ELIGIBLE,
                ProvenanceSummary.empty(), Map.of(), Instant.now(), Instant.now()
            );
            KnowledgeDocument docOrg = new KnowledgeDocument(
                null, v1.id(), KnowledgeSourceType.ARCHIVE_DESCRIPTION, recOrgOnly, 1,
                recOrgOnly, colOrgA, orgA, catId, "en", "Confidential Org A Ritual", "Confidential Org A Ritual",
                "Sacred ritual chant belonging strictly to Org A community.", "Sacred ritual chant belonging strictly to Org A community.",
                "h2", normalizer.version(), "ORGANIZATION", "PUBLISHED", KnowledgeDocument.EligibilityStatus.ELIGIBLE,
                ProvenanceSummary.empty(), Map.of(), Instant.now(), Instant.now()
            );

            pipeline.processDocument(docPub, v1, false);
            pipeline.processDocument(docOrg, v1, false);
            indexRepo.updateIndexVersionStatus(v1.id(), IndexVersionStatus.VALIDATED, 2, 2, "{\"valid\":true}");
            indexRepo.activateIndexVersionAtomically(v1.id());

            SearchAuthorizationService authSvc = new SearchAuthorizationService(queryRepo, indexRepo, null, null, jdbc) {
                @Override public void assertUserActive(UUID uid) {}
            };
            HybridSearchService searchService = new HybridSearchService(indexRepo, queryRepo, registry, new RrfRankingService(), authSvc);

            // Org A member sees Org A internal record; Org B member CANNOT see it (tenant isolation)
            SearchResultPage resA = searchService.search(new SearchQuery("Sacred ritual chant", SearchMode.HYBRID, List.of("en"), List.of(), List.of(), List.of(), null, false, true, 0, 10), userA, false);
            SearchResultPage resB = searchService.search(new SearchQuery("Sacred ritual chant", SearchMode.HYBRID, List.of("en"), List.of(), List.of(), List.of(), null, false, true, 0, 10), userB, false);
            assertEquals(1, resA.totalGroups());
            assertEquals(0, resB.totalGroups());

            // Immediate revocation: remove userA membership -> discoverability ends immediately without deleting vectors!
            jdbc.update("UPDATE organization_memberships SET status = 'REMOVED' WHERE user_id = ?", userA);
            SearchResultPage resAAfterRevoke = searchService.search(new SearchQuery("Sacred ritual chant", SearchMode.HYBRID, List.of("en"), List.of(), List.of(), List.of(), null, false, true, 0, 10), userA, false);
            assertEquals(0, resAAfterRevoke.totalGroups());
        }
    }
}
