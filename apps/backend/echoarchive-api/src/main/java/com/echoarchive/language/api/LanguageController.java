package com.echoarchive.language.api;

import com.echoarchive.language.domain.model.Dialect;
import com.echoarchive.language.domain.model.Language;
import com.echoarchive.language.domain.model.Script;
import com.echoarchive.language.domain.service.LanguageService;
import com.echoarchive.shared.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Language API controller
 */
@RestController
@RequestMapping("/api/v1")
public class LanguageController {
    
    private final LanguageService languageService;
    
    public LanguageController(LanguageService languageService) {
        this.languageService = languageService;
    }
    
    @GetMapping("/languages")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Language[]> listLanguages(@CurrentUser UUID userId) {
        var languages = languageService.getAllActiveLanguages();
        return ResponseEntity.ok(languages.toArray(Language[]::new));
    }
    
    @GetMapping("/languages/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Language> getLanguage(@PathVariable UUID id) {
        var language = languageService.getLanguage(id);
        return ResponseEntity.ok(language);
    }
    
    @GetMapping("/languages/{id}/dialects")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Dialect[]> listDialects(@PathVariable UUID id, @CurrentUser UUID userId) {
        var dialects = languageService.getDialectsByLanguageId(id);
        return ResponseEntity.ok(dialects.toArray(Dialect[]::new));
    }
    
    @GetMapping("/languages/{id}/active-dialects")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Dialect[]> listActiveDialects(@PathVariable UUID id, @CurrentUser UUID userId) {
        var dialects = languageService.getActiveDialectsByLanguageId(id);
        return ResponseEntity.ok(dialects.toArray(Dialect[]::new));
    }
    
    @PostMapping("/languages")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Language> createLanguage(
        @CurrentUser UUID userId,
        @RequestBody CreateLanguageRequest request
    ) {
        var language = Language.builder()
            .code(request.code())
            .name(request.name())
            .nativeName(request.nativeName())
            .family(request.family())
            .active(request.active())
            .rightToLeft(request.rightToLeft())
            .build();
        
        var saved = languageService.createLanguage(language);
        return ResponseEntity.ok(saved);
    }
    
    @PostMapping("/languages/{id}/dialects")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Dialect> createDialect(
        @PathVariable UUID id,
        @CurrentUser UUID userId,
        @RequestBody CreateDialectRequest request
    ) {
        var dialect = Dialect.builder()
            .languageId(id)
            .name(request.name())
            .region(request.region())
            .description(request.description())
            .communityName(request.communityName())
            .active(request.active())
            .build();
        
        var saved = languageService.createDialect(dialect);
        return ResponseEntity.ok(saved);
    }
    
    @GetMapping("/scripts")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Script[]> listScripts(@CurrentUser UUID userId) {
        var scripts = languageService.getAllScripts();
        return ResponseEntity.ok(scripts.toArray(Script[]::new));
    }
}

record CreateLanguageRequest(
    String code,
    String name,
    String nativeName,
    String family,
    boolean active,
    boolean rightToLeft
) {}

record CreateDialectRequest(
    String name,
    String region,
    String description,
    String communityName,
    boolean active
) {}
