package com.echoarchive.search.domain.model;

import java.util.UUID;

/**
 * Structural anchor and provenance reference allowing UI clients to jump to exact page,
 * audio/video timestamp, segment, paragraph, claim, or terminology entry.
 */
public record SourceReference(
    KnowledgeSourceType sourceType,
    UUID sourceId,
    int sourceVersion,
    UUID archiveRecordId,
    UUID collectionId,
    UUID organizationId,
    String languageCode,
    Integer pageNumber,
    Long startTimeMs,
    Long endTimeMs,
    UUID segmentId,
    Integer paragraphIndex,
    String speakerLabel,
    UUID claimId,
    UUID termId,
    String deepLinkAnchor
) {
    public static String buildAnchor(
        KnowledgeSourceType sourceType,
        Integer pageNumber,
        Long startTimeMs,
        Integer paragraphIndex,
        UUID segmentId
    ) {
        if (pageNumber != null && pageNumber > 0) {
            return "#page=" + pageNumber;
        }
        if (startTimeMs != null && startTimeMs >= 0) {
            return "#t=" + (startTimeMs / 1000.0);
        }
        if (segmentId != null) {
            return "#segment=" + segmentId;
        }
        if (paragraphIndex != null && paragraphIndex >= 0) {
            return "#p=" + paragraphIndex;
        }
        return "#" + (sourceType != null ? sourceType.name().toLowerCase() : "source");
    }
}
