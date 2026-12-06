package com.echoarchive.community.domain.service;

import com.echoarchive.community.config.CommunityProperties;
import com.echoarchive.community.domain.model.*;
import com.echoarchive.community.domain.port.ArchiveIntegrationPort;
import com.echoarchive.community.domain.port.CommunityAuthorizationPort;
import com.echoarchive.community.domain.port.CommunityEventPublisher;
import com.echoarchive.community.domain.port.CommunityRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class AnnotationService {

    private final CommunityRepository repository;
    private final CommunityAuthorizationPort authorizationPort;
    private final ArchiveIntegrationPort archivePort;
    private final CommunityEventPublisher eventPublisher;
    private final CommunityProperties properties;

    public AnnotationService(
        CommunityRepository repository,
        CommunityAuthorizationPort authorizationPort,
        ArchiveIntegrationPort archivePort,
        CommunityEventPublisher eventPublisher,
        CommunityProperties properties
    ) {
        this.repository = repository;
        this.authorizationPort = authorizationPort;
        this.archivePort = archivePort;
        this.eventPublisher = eventPublisher;
        this.properties = properties;
    }

    @Transactional
    public Annotation createAnnotation(
        UUID userId,
        boolean platformAdmin,
        UUID archiveRecordId,
        AnnotationTargetType targetType,
        UUID targetId,
        Map<String, Object> targetReference,
        String content,
        AnnotationType annotationType
    ) {
        authorizationPort.assertCanCreateInRecord(userId, archiveRecordId, "community.annotation.create", platformAdmin);
        if (content == null || content.isBlank() || content.length() > properties.getMaxCommentLength()) {
            throw new IllegalArgumentException("Annotation content must be 1.." + properties.getMaxCommentLength() + " characters");
        }
        var record = archivePort.getRecordMetadata(archiveRecordId);
        Instant now = Instant.now();

        Annotation created = repository.createAnnotation(new Annotation(
            UUID.randomUUID(),
            record.organizationId(),
            archiveRecordId,
            record.versionNumber(),
            targetType != null ? targetType : AnnotationTargetType.RECORD_DESCRIPTION,
            targetId,
            targetReference != null ? targetReference : Map.of(),
            userId,
            content.trim(),
            List.of(),
            annotationType != null ? annotationType : AnnotationType.CULTURAL_CONTEXT,
            AnnotationStatus.OPEN,
            null,
            null,
            0L,
            now,
            now
        ));

        eventPublisher.publishOutboxAndAudit(
            "echoarchive.community.annotation.created.v1",
            "COMMUNITY_ANNOTATION_CREATED",
            userId,
            record.organizationId(),
            "ANNOTATION",
            created.id(),
            Map.of("recordId", archiveRecordId.toString(), "sourceVersion", record.versionNumber())
        );
        return created;
    }

    public List<Annotation> listForRecord(UUID archiveRecordId, UUID userId, boolean platformAdmin, AnnotationStatus statusFilter, int page, int size) {
        authorizationPort.assertCanAccessArchiveRecord(userId, archiveRecordId, platformAdmin);
        var record = archivePort.getRecordMetadata(archiveRecordId);
        // Ensure any outdated open annotations whose source version has changed are marked STALE cleanly
        repository.markStaleAnnotationsForRecord(archiveRecordId, record.versionNumber());

        List<Annotation> items = repository.listAnnotationsByRecord(archiveRecordId, statusFilter, Math.max(0, page), Math.max(1, Math.min(size, 100)));
        return items.stream()
            .filter(a -> a.status() != AnnotationStatus.REMOVED && a.status() != AnnotationStatus.HIDDEN || platformAdmin)
            .toList();
    }

    public Annotation getAnnotation(UUID annotationId, UUID userId, boolean platformAdmin) {
        authorizationPort.assertUserActive(userId);
        Annotation a = repository.findAnnotationById(annotationId)
            .orElseThrow(() -> new CommunityNotFoundException("Annotation not found: " + annotationId));
        authorizationPort.assertCanAccessArchiveRecord(userId, a.archiveRecordId(), platformAdmin);
        var record = archivePort.getRecordMetadata(a.archiveRecordId());
        if (a.status() == AnnotationStatus.OPEN && a.sourceVersion() < record.versionNumber()) {
            repository.markStaleAnnotationsForRecord(a.archiveRecordId(), record.versionNumber());
            return repository.findAnnotationById(annotationId).orElse(a);
        }
        return a;
    }

    @Transactional
    public Annotation updateAnnotation(UUID annotationId, UUID userId, boolean platformAdmin, String newContent, boolean reanchorToCurrentVersion) {
        Annotation existing = getAnnotation(annotationId, userId, platformAdmin);
        if (!existing.createdBy().equals(userId) && !platformAdmin) {
            throw new AccessDeniedException("Only annotation author can update this annotation");
        }
        if (newContent == null || newContent.isBlank() || newContent.length() > properties.getMaxCommentLength()) {
            throw new IllegalArgumentException("Invalid annotation content");
        }
        var record = archivePort.getRecordMetadata(existing.archiveRecordId());

        List<Map<String, Object>> history = new ArrayList<>(existing.editHistory() != null ? existing.editHistory() : List.of());
        history.add(Map.of(
            "previousContent", existing.content(),
            "previousVersion", existing.sourceVersion(),
            "editedAt", Instant.now().toString()
        ));

        int nextSourceVersion = reanchorToCurrentVersion ? record.versionNumber() : existing.sourceVersion();
        AnnotationStatus nextStatus = reanchorToCurrentVersion ? AnnotationStatus.OPEN
            : (existing.sourceVersion() < record.versionNumber() ? AnnotationStatus.STALE : existing.status());

        return repository.updateAnnotation(new Annotation(
            existing.id(), existing.organizationId(), existing.archiveRecordId(), nextSourceVersion,
            existing.targetType(), existing.targetId(), existing.targetReference(), existing.createdBy(),
            newContent.trim(), history, existing.annotationType(), nextStatus,
            existing.resolvedBy(), existing.resolvedAt(), existing.version(), existing.createdAt(), Instant.now()
        ));
    }

    @Transactional
    public Annotation resolveAnnotation(UUID annotationId, UUID userId, boolean platformAdmin) {
        Annotation existing = getAnnotation(annotationId, userId, platformAdmin);
        boolean canResolve = existing.createdBy().equals(userId) || platformAdmin
            || authorizationPort.hasOrganizationPermission(userId, existing.organizationId(), "community.contribution.review", false);
        if (!canResolve) {
            throw new AccessDeniedException("User lacks permission to resolve annotation");
        }
        return repository.updateAnnotation(new Annotation(
            existing.id(), existing.organizationId(), existing.archiveRecordId(), existing.sourceVersion(),
            existing.targetType(), existing.targetId(), existing.targetReference(), existing.createdBy(),
            existing.content(), existing.editHistory(), existing.annotationType(), AnnotationStatus.RESOLVED,
            userId, Instant.now(), existing.version(), existing.createdAt(), Instant.now()
        ));
    }
}
