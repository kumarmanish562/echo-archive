package com.echoarchive.taxonomy.api;

import com.echoarchive.taxonomy.api.dto.CategoryResponse;
import com.echoarchive.taxonomy.api.dto.HistoricalPeriodResponse;
import com.echoarchive.taxonomy.api.dto.LanguageResponse;
import com.echoarchive.taxonomy.domain.service.TaxonomyService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Taxonomy API controller
 */
@RestController
@RequestMapping("/api/v1")
public class TaxonomyController {
    
    private final TaxonomyService taxonomyService;
    
    public TaxonomyController(TaxonomyService taxonomyService) {
        this.taxonomyService = taxonomyService;
    }
    
    @GetMapping("/categories")
    public ResponseEntity<CategoryResponse[]> getCategories() {
        var categories = taxonomyService.getAllCategories();
        return ResponseEntity.ok(categories.stream().map(this::toResponse).toArray(CategoryResponse[]::new));
    }
    
    @GetMapping("/categories/{code}")
    public ResponseEntity<CategoryResponse> getCategoryByCode(@PathVariable String code) {
        var category = taxonomyService.getCategoryByCode(code);
        return category.map(this::toResponse)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/languages")
    public ResponseEntity<LanguageResponse[]> getLanguages() {
        var languages = taxonomyService.getAllLanguages();
        return ResponseEntity.ok(languages.stream().map(this::toResponse).toArray(LanguageResponse[]::new));
    }
    
    @GetMapping("/languages/{code}")
    public ResponseEntity<LanguageResponse> getLanguageByCode(@PathVariable String code) {
        var language = taxonomyService.getLanguageByCode(code);
        return language.map(this::toResponse)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping("/historical-periods")
    public ResponseEntity<HistoricalPeriodResponse[]> getHistoricalPeriods() {
        var periods = taxonomyService.getAllHistoricalPeriods();
        return ResponseEntity.ok(periods.stream().map(this::toResponse).toArray(HistoricalPeriodResponse[]::new));
    }
    
    private CategoryResponse toResponse(com.echoarchive.taxonomy.domain.model.ArchiveCategory category) {
        return new CategoryResponse(
            category.getId(),
            category.getCode(),
            category.getName(),
            category.getDescription(),
            category.isActive(),
            category.getSortOrder()
        );
    }
    
    private LanguageResponse toResponse(com.echoarchive.taxonomy.domain.model.Language language) {
        return new LanguageResponse(
            language.getId(),
            language.getCode(),
            language.getName(),
            language.getNativeName(),
            language.getDescription(),
            language.isActive(),
            language.getScript(),
            language.getRegion()
        );
    }
    
    private HistoricalPeriodResponse toResponse(com.echoarchive.taxonomy.domain.model.HistoricalPeriod period) {
        return new HistoricalPeriodResponse(
            period.getId(),
            period.getName(),
            period.getDescription(),
            period.getStartYear(),
            period.getEndYear(),
            period.getDatePrecision().name(),
            period.getRegion(),
            period.getCreatedAt()
        );
    }
}