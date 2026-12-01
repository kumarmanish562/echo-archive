package com.echoarchive.provenance.api;

import com.echoarchive.provenance.domain.model.ProvenanceRecord;
import com.echoarchive.provenance.domain.service.ProvenanceService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST API controller for provenance management
 */
@RestController
@RequestMapping("/api/v1/provenance")
public class ProvenanceController {
    
    private final ProvenanceService provenanceService;
    
    public ProvenanceController(ProvenanceService provenanceService) {
        this.provenanceService = provenanceService;
    }
    
    @PostMapping
    public ResponseEntity<ProvenanceRecord> createProvenance(
        @RequestParam UUID userId,
        @RequestParam UUID organizationId,
        @RequestParam UUID archiveRecordId,
        @RequestBody ProvenanceRecord record
    ) {
        ProvenanceRecord created = provenanceService.createProvenance(userId, organizationId, archiveRecordId, record);
        return ResponseEntity.ok(created);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<ProvenanceRecord> getProvenance(@PathVariable UUID id) {
        ProvenanceRecord record = provenanceService.getProvenance(id);
        return ResponseEntity.ok(record);
    }
    
    @GetMapping("/record/{recordId}")
    public ResponseEntity<List<ProvenanceRecord>> getProvenanceByRecordId(@PathVariable UUID recordId) {
        List<ProvenanceRecord> records = provenanceService.getProvenanceByRecordId(recordId);
        return ResponseEntity.ok(records);
    }
}
