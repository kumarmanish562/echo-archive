# Advanced AI Intelligence & Personalized Cultural Discovery

## Overview
EchoArchive's discovery intelligence module (`com.echoarchive.discoveryintelligence`) transforms archive search into an explainable, evidence-grounded heritage exploration engine across Web (`/discover`, `/discover/pathways`, `/settings/discovery`, `/admin/relationships`) and Mobile (`DiscoverHome`, `ResearchPathway`).

All recommendations, relationship traversals, cross-language connections, and research pathways are subject to strict backend live authorization and must cite verifiable archive evidence rather than unverified AI speculation.

## Core Capabilities
1. **Modular Candidate Generation (`RecommendationCandidateProvider`)**:
   - `SemanticCandidateProvider` & `KeywordCandidateProvider` backed by PostgreSQL FTS + pgvector (`HybridSearchService`).
   - `RelationshipCandidateProvider` traversing `APPROVED`/`ACTIVE` cultural relationships (`cultural_relationships` + `cultural_relationship_evidence`).
   - `GeographicCandidateProvider`, `LanguageCandidateProvider` (preserving dialects like `hne` / Chhattisgarhi without flattening), and `HistoricalPeriodCandidateProvider`.
2. **Deterministic Explainable Ranker (`WeightedRecommendationRanker`)**:
   - Formula: `score = (w_s * S + w_r * R + w_l * L + w_t * T + w_c * C + w_g * G) / sum(weights)`
   - Enforces signal merging/deduplication by `archiveRecordId` and per-collection diversity capping (`maxSameCollection`, default `3`).
   - Configurable at runtime via `recommendation_model_configs` and `/api/v1/discovery-intelligence/admin/weights`.
3. **Structured Explainability (`StructuredRecommendationExplainer`)**:
   - Emits human-readable `reasons`, `weightContribution`, `evidence` references, and explicit `uncertaintyNote` strings distinguishing catalog metadata matches from reviewed cultural links.
4. **Bounded Knowledge Graph (`KnowledgeGraphTraversalService`)**:
   - Cycle-safe breadth-first traversal up to `maxGraphDepth = 3`.
   - Enforces live `isRecordViewable` permission checks at every hop and excludes `PROPOSED`, `NEEDS_EVIDENCE`, `REJECTED`, or `DEPRECATED` edges.
   - Explicitly rejects automatic transitive inference of shared cultural origins.
5. **Human-in-the-Loop Relationship Governance (`RelationshipGovernanceService`)**:
   - Lifecycle: `PROPOSED -> UNDER_REVIEW -> APPROVED / ACTIVE / NEEDS_EVIDENCE / REJECTED / CONTESTED / DEPRECATED`.
   - AI-proposed connections start as `PROPOSED`, cannot self-approve, and strong historical claims (`INFLUENCED_BY`, `CONTEMPORARY_VARIANT_OF`, `DERIVED_FROM`) require explicit `evidenceAssessment`.
6. **User-Controlled Personalization (`DiscoveryProfileService`) & Research Pathways (`ResearchPathwayService`)**:
   - Opt-in / opt-out controls (`personalizationEnabled`, `trackingEnabled`), one-click clearing (`DELETE /profile`), and validation rejecting sensitive personal demographic tags.
   - Save, reopen, and export guided `research_pathways` (`PRIVATE`, `ORGANIZATION`, `PUBLIC`) as Markdown with live access revalidation on every node.

## Database Migrations & Permissions
- `V32__create_discovery_intelligence_tables.sql`: `cultural_entities`, non-breaking extensions to `cultural_relationships` and `cultural_relationship_evidence`, `relationship_review_history`, `discovery_profiles`, `discovery_profile_interests`, `recommendation_model_configs`, `recommendation_runs`, `recommendation_items`, `recommendation_feedback`, `research_pathways`, `research_pathway_nodes`, `research_pathway_edges`.
- `V33__add_discovery_intelligence_permissions.sql`: granular `discovery_intelligence.*` permissions mapped across platform, organization steward, reviewer, researcher, contributor, and public roles.

## Security & Cultural Governance Guarantees
- Backend permission checks evaluate live DB membership, collection ACLs, `archive_records.visibility`/`status`, and `search_source_policies.ai_indexing_allowed` + `cultural_sensitivity` before ranking or caching.
- Mobile offline helpers strictly restrict caching to `PUBLIC` items within a 10-minute freshness window.
- Contracts: [discovery-intelligence-api.yaml](../../contracts/openapi/discovery-intelligence-api.yaml) and [discovery-intelligence-events.json](../../contracts/events/discovery-intelligence-events.json).
