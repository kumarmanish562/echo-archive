package com.echoarchive.archive.api;

import com.echoarchive.archive.api.dto.*;
import com.echoarchive.archive.domain.model.ArchiveRecord;
import com.echoarchive.archive.domain.service.ArchiveRecordService;
import com.echoarchive.archive.domain.service.SearchService;
import com.echoarchive.collection.api.dto.ArchiveRecordResponse;
import com.echoarchive.shared.security.CurrentUser;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Archive API controller
 */
@RestController
@RequestMapping("/api/v1")
public class ArchiveController {
    
    private final ArchiveRecordService archiveRecordService;
    private final SearchService searchService;
    
    public ArchiveController(
        ArchiveRecordService archiveRecordService,
        SearchService searchService
    ) {
        this.archiveRecordService = archiveRecordService;
        this.searchService = searchService;
    }
    
    @PostMapping("/records")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ArchiveRecordResponse> createRecord(
        @CurrentUser UUID userId,
        @RequestBody CreateRecordRequest request
    ) {
        var record = ArchiveRecord.builder()
            .collectionId(request.collectionId())
            .title(request.title())
            .slug(request.slug())
            .description(request.description())
            .categoryId(request.categoryId())
            .primaryLanguageId(request.primaryLanguageId())
            .historicalPeriodId(request.historicalPeriodId())
            .region(request.region())
            .creator(request.creator())
            .visibility(ArchiveRecord.Visibility.valueOf(request.visibility()))
            .build();
        
        var savedRecord = archiveRecordService.createRecord(userId, record);
        return ResponseEntity.ok(toResponse(savedRecord));
    }
    
    @GetMapping("/records")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ArchiveRecordResponse[]> searchRecords(
        @CurrentUser UUID userId,
        @RequestParam(required = false) String q,
        @RequestParam(required = false) UUID collectionId,
        @RequestParam(required = false) UUID categoryId,
        @RequestParam(required = false) String languageCode,
        @RequestParam(required = false) UUID historicalPeriodId,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String visibility,
        @PageableDefault(size = 20) Pageable pageable
    ) {
        var searchStatus = status != null ? ArchiveRecord.Status.valueOf(status) : null;
        var searchVisibility = visibility != null ? ArchiveRecord.Visibility.valueOf(visibility) : null;
        
        var records = searchService.searchRecords(
            userId, q, collectionId, categoryId, languageCode,
            historicalPeriodId, searchStatus, searchVisibility,
            pageable.getPageNumber(), pageable.getPageSize()
        );
        
        return ResponseEntity.ok(records.stream().map(this::toResponse).toArray(ArchiveRecordResponse[]::new));
    }
    
    @GetMapping("/records/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ArchiveRecordResponse> getRecord(@PathVariable UUID id) {
        var record = archiveRecordService.getRecord(id);
        return ResponseEntity.ok(toResponse(record));
    }
    
    @PatchMapping("/records/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ArchiveRecordResponse> updateRecord(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        @RequestBody UpdateRecordRequest request
    ) {
        var record = ArchiveRecord.builder()
            .id(id)
            .title(request.title())
            .slug(request.slug())
            .description(request.description())
            .categoryId(request.categoryId())
            .primaryLanguageId(request.primaryLanguageId())
            .historicalPeriodId(request.historicalPeriodId())
            .region(request.region())
            .creator(request.creator())
            .visibility(ArchiveRecord.Visibility.valueOf(request.visibility()))
            .build();
        
        var savedRecord = archiveRecordService.updateRecord(id, userId, record);
        return ResponseEntity.ok(toResponse(savedRecord));
    }
    
    @PostMapping("/records/{id}/submit")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ArchiveRecordResponse> submitRecord(
        @PathVariable UUID id,
        @CurrentUser UUID userId
    ) {
        var record = archiveRecordService.submitRecord(id, userId);
        return ResponseEntity.ok(toResponse(record));
    }
    
    @PostMapping("/records/{id}/archive")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ArchiveRecordResponse> archiveRecord(
        @PathVariable UUID id,
        @CurrentUser UUID userId
    ) {
        var record = archiveRecordService.archiveRecord(id, userId);
        return ResponseEntity.ok(toResponse(record));
    }
    
    @GetMapping("/records/{id}/versions")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<VersionResponse[]> getRecordVersions(@PathVariable UUID id) {
        var versions = archiveRecordService.getRecordVersions(id);
        return ResponseEntity.ok(versions.stream().map(this::toVersionResponse).toArray(VersionResponse[]::new));
    }
    
    @GetMapping("/records/{id}/versions/{version}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<VersionResponse> getRecordVersion(
        @PathVariable UUID id,
        @PathVariable int version
    ) {
        var versionData = archiveRecordService.getVersion(id, version);
        return ResponseEntity.ok(toVersionResponse(versionData));
    }
    
    @PostMapping("/records/{id}/versions/{version}/restore")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ArchiveRecordResponse> restoreVersion(
        @PathVariable UUID id,
        @PathVariable int version,
        @CurrentUser UUID userId
    ) {
        var restored = archiveRecordService.restoreVersion(id, version, userId);
        return ResponseEntity.ok(toResponse(restored));
    }
    
    private ArchiveRecordResponse toResponse(ArchiveRecord record) {
        return new ArchiveRecordResponse(
            record.getId(),
            record.getOrganizationId(),
            record.getCollectionId(),
            null, // TODO: Load collection name
            record.getTitle(),
            record.getSlug(),
            record.getDescription(),
            record.getCategoryId(),
            null, // TODO: Load category code
            null, // TODO: Load category name
            record.getPrimaryLanguageId(),
            null, // TODO: Load language code
            null, // TODO: Load language name
            record.getHistoricalPeriodId(),
            record.getRegion(),
            record.getCreator(),
            null, // TODO: Load contributor name
            record.getVisibility().name(),
            record.getStatus().name(),
            record.getVersionNumber(),
            record.getCreatedAt(),
            record.getUpdatedAt()
        );
    }
    
    private VersionResponse toVersionResponse(com.echoarchive.versioning.domain.model.ArchiveRecordVersion version) {
        return new VersionResponse(
            version.getId(),
            version.getArchiveRecordId(),
            version.getVersionNumber(),
            version.getSnapshot(),
            version.getChangeSummary(),
            version.getChangedById(),
            version.getCreatedAt()
        );
    }
}