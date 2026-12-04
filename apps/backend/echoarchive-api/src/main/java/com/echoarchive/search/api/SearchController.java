package com.echoarchive.search.api;

import com.echoarchive.search.api.dto.ChunkDetailResponse;
import com.echoarchive.search.api.dto.SearchRequest;
import com.echoarchive.search.api.dto.SearchResponse;
import com.echoarchive.search.domain.model.KnowledgeSourceType;
import com.echoarchive.search.domain.model.SearchMode;
import com.echoarchive.search.domain.model.SearchQuery;
import com.echoarchive.search.domain.service.HybridSearchService;
import com.echoarchive.search.domain.service.SearchAuthorizationService;
import com.echoarchive.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/search")
public class SearchController {

    private final HybridSearchService searchService;
    private final SearchAuthorizationService authorizationService;

    public SearchController(
        HybridSearchService searchService,
        SearchAuthorizationService authorizationService
    ) {
        this.searchService = searchService;
        this.authorizationService = authorizationService;
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<SearchResponse> searchPost(
        @CurrentUser UUID userId,
        Authentication authentication,
        @Valid @RequestBody SearchRequest request
    ) {
        boolean platformAdmin = authorizationService.isPlatformAdmin(authentication);
        var query = new SearchQuery(
            request.query(),
            request.mode() != null ? request.mode() : SearchMode.HYBRID,
            request.languageCodes(),
            request.categoryIds(),
            request.collectionIds(),
            request.sourceTypes(),
            request.organizationId(),
            Boolean.TRUE.equals(request.verifiedOnly()),
            request.groupByRecord() == null || request.groupByRecord(),
            request.page() != null ? request.page() : 0,
            request.size() != null ? request.size() : 20
        );
        return ResponseEntity.ok(SearchResponse.from(searchService.search(query, userId, platformAdmin)));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<SearchResponse> searchGet(
        @CurrentUser UUID userId,
        Authentication authentication,
        @RequestParam(value = "q", required = false) String q,
        @RequestParam(value = "mode", required = false) SearchMode mode,
        @RequestParam(value = "languages", required = false) List<String> languages,
        @RequestParam(value = "categoryId", required = false) List<UUID> categoryIds,
        @RequestParam(value = "collectionId", required = false) List<UUID> collectionIds,
        @RequestParam(value = "sourceTypes", required = false) List<KnowledgeSourceType> sourceTypes,
        @RequestParam(value = "organizationId", required = false) UUID organizationId,
        @RequestParam(value = "verifiedOnly", required = false, defaultValue = "false") boolean verifiedOnly,
        @RequestParam(value = "groupByRecord", required = false, defaultValue = "true") boolean groupByRecord,
        @RequestParam(value = "page", required = false, defaultValue = "0") int page,
        @RequestParam(value = "size", required = false, defaultValue = "20") int size
    ) {
        boolean platformAdmin = authorizationService.isPlatformAdmin(authentication);
        var query = new SearchQuery(
            q,
            mode != null ? mode : SearchMode.HYBRID,
            languages,
            categoryIds,
            collectionIds,
            sourceTypes,
            organizationId,
            verifiedOnly,
            groupByRecord,
            page,
            size
        );
        return ResponseEntity.ok(SearchResponse.from(searchService.search(query, userId, platformAdmin)));
    }

    @GetMapping("/chunks/{chunkId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ChunkDetailResponse> getChunk(
        @PathVariable UUID chunkId,
        @CurrentUser UUID userId,
        Authentication authentication
    ) {
        boolean platformAdmin = authorizationService.isPlatformAdmin(authentication);
        var chunk = authorizationService.getAuthorizedChunk(chunkId, userId, platformAdmin);
        return ResponseEntity.ok(ChunkDetailResponse.from(chunk));
    }

    @GetMapping("/sources/{sourceType}/{sourceId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<ChunkDetailResponse>> getSourceChunks(
        @PathVariable KnowledgeSourceType sourceType,
        @PathVariable UUID sourceId,
        @CurrentUser UUID userId,
        Authentication authentication
    ) {
        boolean platformAdmin = authorizationService.isPlatformAdmin(authentication);
        var chunks = authorizationService.getAuthorizedSourceChunks(sourceType, sourceId, userId, platformAdmin)
            .stream()
            .map(ChunkDetailResponse::from)
            .toList();
        return ResponseEntity.ok(chunks);
    }
}
