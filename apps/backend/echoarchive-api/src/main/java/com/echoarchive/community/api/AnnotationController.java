package com.echoarchive.community.api;

import com.echoarchive.community.api.dto.ContributionAndAnnotationDtos.CreateAnnotationRequest;
import com.echoarchive.community.api.dto.ContributionAndAnnotationDtos.UpdateAnnotationRequest;
import com.echoarchive.community.domain.model.Annotation;
import com.echoarchive.community.domain.model.AnnotationStatus;
import com.echoarchive.community.domain.port.CommunityAuthorizationPort;
import com.echoarchive.community.domain.service.AnnotationService;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/community")
public class AnnotationController {

    private final AnnotationService annotationService;
    private final CommunityAuthorizationPort authorizationPort;

    public AnnotationController(AnnotationService annotationService, CommunityAuthorizationPort authorizationPort) {
        this.annotationService = annotationService;
        this.authorizationPort = authorizationPort;
    }

    @PostMapping("/annotations")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Annotation> createAnnotation(
        @CurrentUser UUID userId,
        Authentication authentication,
        @Valid @RequestBody CreateAnnotationRequest req
    ) {
        return ResponseEntity.ok(annotationService.createAnnotation(
            userId, authorizationPort.isPlatformAdmin(authentication),
            req.archiveRecordId(), req.targetType(), req.targetId(),
            req.targetReference(), req.content(), req.annotationType()
        ));
    }

    @GetMapping("/records/{recordId}/annotations")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Annotation>> listRecordAnnotations(
        @PathVariable UUID recordId,
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestParam(required = false) AnnotationStatus status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "50") int size
    ) {
        return ResponseEntity.ok(annotationService.listForRecord(
            recordId, userId, authorizationPort.isPlatformAdmin(authentication), status, page, size
        ));
    }

    @GetMapping("/annotations/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Annotation> getAnnotation(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication
    ) {
        return ResponseEntity.ok(annotationService.getAnnotation(
            id, userId, authorizationPort.isPlatformAdmin(authentication)
        ));
    }

    @PatchMapping("/annotations/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Annotation> updateAnnotation(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication,
        @Valid @RequestBody UpdateAnnotationRequest req
    ) {
        return ResponseEntity.ok(annotationService.updateAnnotation(
            id, userId, authorizationPort.isPlatformAdmin(authentication), req.content(), req.reanchorToCurrentVersion()
        ));
    }

    @PostMapping("/annotations/{id}/resolve")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Annotation> resolveAnnotation(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        Authentication authentication
    ) {
        return ResponseEntity.ok(annotationService.resolveAnnotation(
            id, userId, authorizationPort.isPlatformAdmin(authentication)
        ));
    }
}
