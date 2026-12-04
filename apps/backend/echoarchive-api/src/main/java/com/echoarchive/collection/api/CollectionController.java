package com.echoarchive.collection.api;

import com.echoarchive.archive.api.dto.ArchiveRecordResponse;
import com.echoarchive.collection.api.dto.*;
import com.echoarchive.collection.domain.model.Collection;
import com.echoarchive.collection.domain.model.CollectionStatistics;
import com.echoarchive.collection.domain.service.CollectionService;
import com.echoarchive.shared.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Collection API controller
 */
@RestController
@RequestMapping("/api/v1")
public class CollectionController {
    
    private final CollectionService collectionService;
    
    public CollectionController(CollectionService collectionService) {
        this.collectionService = collectionService;
    }
    
    @PostMapping("/collections")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CollectionResponse> createCollection(
        @CurrentUser UUID userId,
        @RequestBody CreateCollectionRequest request
    ) {
        var collection = Collection.builder()
            .organizationId(request.organizationId())
            .name(request.name())
            .slug(request.slug())
            .description(request.description())
            .visibility(Collection.Visibility.valueOf(request.visibility()))
            .build();
        
        var savedCollection = collectionService.createCollection(userId, collection);
        return ResponseEntity.ok(toResponse(savedCollection));
    }
    
    @GetMapping("/collections")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CollectionResponse[]> listCollections(@CurrentUser UUID userId) {
        var collections = collectionService.listAccessibleCollections(userId);
        return ResponseEntity.ok(collections.stream().map(this::toResponse).toArray(CollectionResponse[]::new));
    }
    
    @GetMapping("/collections/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CollectionResponse> getCollection(@PathVariable UUID id) {
        var collection = collectionService.getCollection(id);
        return ResponseEntity.ok(toResponse(collection));
    }
    
    @PatchMapping("/collections/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CollectionResponse> updateCollection(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        @RequestBody UpdateCollectionRequest request
    ) {
        var collection = Collection.builder()
            .id(id)
            .organizationId(request.organizationId())
            .name(request.name())
            .slug(request.slug())
            .description(request.description())
            .coverAssetId(request.coverAssetId())
            .visibility(Collection.Visibility.valueOf(request.visibility()))
            .build();
        
        var savedCollection = collectionService.updateCollection(id, userId, collection);
        return ResponseEntity.ok(toResponse(savedCollection));
    }
    
    @PostMapping("/collections/{id}/archive")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CollectionResponse> archiveCollection(
        @PathVariable UUID id,
        @CurrentUser UUID userId
    ) {
        var collection = collectionService.archiveCollection(id, userId);
        return ResponseEntity.ok(toResponse(collection));
    }
    
    @PostMapping("/collections/{id}/restore")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CollectionResponse> restoreCollection(
        @PathVariable UUID id,
        @CurrentUser UUID userId
    ) {
        var collection = collectionService.restoreCollection(id, userId);
        return ResponseEntity.ok(toResponse(collection));
    }
    
    @GetMapping("/collections/{id}/records")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ArchiveRecordResponse[]> listCollectionRecords(
        @PathVariable UUID id
    ) {
        // TODO: Implement after archive record service is ready
        return ResponseEntity.ok(new ArchiveRecordResponse[0]);
    }
    
    @GetMapping("/collections/{id}/statistics")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CollectionStatisticsResponse> getCollectionStatistics(@PathVariable UUID id) {
        var statistics = collectionService.getCollectionStatistics(id);
        return ResponseEntity.ok(toStatisticsResponse(statistics));
    }
    
    private CollectionResponse toResponse(Collection collection) {
        return new CollectionResponse(
            collection.getId(),
            collection.getOrganizationId(),
            collection.getName(),
            collection.getSlug(),
            collection.getDescription(),
            collection.getCoverAssetId(),
            collection.getVisibility().name(),
            collection.getStatus().name(),
            collection.getCreatedById(),
            collection.getUpdatedById(),
            collection.getCreatedAt(),
            collection.getUpdatedAt()
        );
    }
    
    private CollectionStatisticsResponse toStatisticsResponse(CollectionStatistics statistics) {
        return new CollectionStatisticsResponse(
            statistics.getCollectionId(),
            statistics.getTotalRecords(),
            statistics.getPublishedRecords(),
            statistics.getDraftRecords(),
            statistics.getLastRecordCreatedAt(),
            statistics.getLastRecordCreatedAtInstant()
        );
    }
}