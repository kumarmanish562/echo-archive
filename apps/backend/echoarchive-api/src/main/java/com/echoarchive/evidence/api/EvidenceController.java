package com.echoarchive.evidence.api;

import com.echoarchive.evidence.domain.model.Evidence;
import com.echoarchive.evidence.domain.service.EvidenceService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST API controller for evidence management
 */
@RestController
@RequestMapping("/api/v1/evidence")
public class EvidenceController {
    
    private final EvidenceService evidenceService;
    
    public EvidenceController(EvidenceService evidenceService) {
        this.evidenceService = evidenceService;
    }
    
    @PostMapping
    public ResponseEntity<Evidence> registerEvidence(
        @RequestParam UUID userId,
        @RequestParam UUID organizationId,
        @RequestParam UUID archiveRecordId,
        @RequestBody Evidence evidence
    ) {
        Evidence created = evidenceService.registerEvidence(userId, organizationId, archiveRecordId, evidence);
        return ResponseEntity.ok(created);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Evidence> getEvidence(@PathVariable UUID id) {
        Evidence evidence = evidenceService.getEvidence(id);
        return ResponseEntity.ok(evidence);
    }
    
    @GetMapping("/record/{recordId}")
    public ResponseEntity<List<Evidence>> getEvidenceByRecordId(@PathVariable UUID recordId) {
        List<Evidence> evidenceList = evidenceService.getEvidenceByRecordId(recordId);
        return ResponseEntity.ok(evidenceList);
    }
}
