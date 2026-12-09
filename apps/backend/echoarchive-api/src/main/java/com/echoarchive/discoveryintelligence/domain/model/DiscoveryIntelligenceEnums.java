package com.echoarchive.discoveryintelligence.domain.model;

public final class DiscoveryIntelligenceEnums {

    private DiscoveryIntelligenceEnums() {}

    public enum EntityType {
        ARCHIVE_RECORD,
        CULTURAL_PRACTICE,
        MUSIC,
        INSTRUMENT,
        PERSON,
        ORGANIZATION,
        LOCATION,
        HISTORICAL_EVENT,
        LANGUAGE,
        HISTORICAL_PERIOD
    }

    public enum KnowledgeRelationshipType {
        RELATED_TO(false),
        ASSOCIATED_WITH(false),
        PRACTICED_IN(false),
        DOCUMENTED_IN(false),
        CREATED_IN(false),
        PRESERVED_IN(false),
        INFLUENCED_BY(true),
        CONTEMPORARY_VARIANT_OF(true),
        PART_OF(false),
        USES_INSTRUMENT(false),
        PERFORMED_DURING(false),
        TRANSLATED_FROM(false),
        DERIVED_FROM(true),
        REFERENCES(false);

        private final boolean requiresStrongEvidence;

        KnowledgeRelationshipType(boolean requiresStrongEvidence) {
            this.requiresStrongEvidence = requiresStrongEvidence;
        }

        public boolean requiresStrongEvidence() {
            return requiresStrongEvidence;
        }
    }

    public enum RelationshipStatus {
        PROPOSED,
        UNDER_REVIEW,
        NEEDS_EVIDENCE,
        APPROVED,
        ACTIVE,
        REJECTED,
        CONTESTED,
        DEPRECATED;

        public boolean isDiscoverableForDiscovery() {
            return this == APPROVED || this == ACTIVE;
        }
    }

    public enum ProposalOrigin {
        HUMAN,
        AI_PROPOSED
    }

    public enum RelationshipReviewDecision {
        START_REVIEW,
        APPROVE,
        ACTIVATE,
        REQUEST_EVIDENCE,
        REJECT,
        MARK_CONTESTED,
        DEPRECATE
    }

    public enum RecommendationCategory {
        PERSONALIZED,
        RELATED_RECORDS,
        SAME_REGION,
        SAME_LANGUAGE,
        SAME_HISTORICAL_PERIOD,
        SAME_CULTURAL_CATEGORY,
        CROSS_LANGUAGE,
        RESEARCH_DISCOVERY,
        RECENTLY_ADDED
    }

    public enum FeedbackType {
        RELEVANT,
        PARTIALLY_RELEVANT,
        NOT_RELEVANT,
        WRONG_LANGUAGE,
        DUPLICATE,
        INCORRECT_RELATIONSHIP,
        INSUFFICIENT_EVIDENCE
    }

    public enum PathwayVisibility {
        PRIVATE,
        ORGANIZATION,
        PUBLIC
    }
}
