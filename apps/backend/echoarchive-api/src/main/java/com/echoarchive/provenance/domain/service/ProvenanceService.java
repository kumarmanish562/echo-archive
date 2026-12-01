package com.echoarchive.provenance.domain.service;

import com.echoarchive.collection.domain.repository.AccessControlRepository;
import com.echoarchive.provenance.domain.exception.ProvenanceNotFoundException;
import com.echoarchive.provenance.domain.model.ProvenanceRecord;
import com.echoarchive.provenance.domain.repository.ProvenanceRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service for provenance management
 */
@Service
@Transactional
public class ProvenanceService {
    
    private final ProvenanceRepository provenanceRepository;
    private final AccessControlRepository accessControlRepository;
    
    public ProvenanceService(
        ProvenanceRepository provenanceRepository,
        AccessControlRepository accessControlRepository
    ) {
        this.provenanceRepository = provenanceRepository;
        this.accessControlRepository = accessControlRepository;
    }
    
    public ProvenanceRecord createProvenance(UUID userId, UUID organizationId, UUID archiveRecordId, ProvenanceRecord record) {
        if (!accessControlRepository.canUserCreateCollection(userId, organizationId)) {
            throw new AccessDeniedException("User does not have permission to create provenance for this organization");
        }
        
        record = ProvenanceRecord.builder()
            .id(record.getId())
            .organizationId(organizationId)
            .archiveRecordId(archiveRecordId)
            .mediaAssetId(record.getMediaAssetId())
            .sourceType(record.getSourceType())
            .sourceName(record.getSourceName())
            .collectionDate(record.getCollectionDate())
            .collectionDatePrecision(record.getCollectionDatePrecision())
            .originalCreationDate(record.getOriginalCreationDate())
            .creationDatePrecision(record.getCreationDatePrecision())
            .collectionLocation(record.getCollectionLocation())
            .acquisitionMethod(record.getAcquisitionMethod())
            .attributionStatement(record.getAttributionStatement())
            .rightsReference(record.getRightsReference())
            .confidence(record.getConfidence())
            .notes(record.getNotes())
            .createdBy(userId)
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();
        
        return provenanceRepository.save(record);
    }
    
    public ProvenanceRecord getProvenance(UUID id) {
        return provenanceRepository.findById(id)
            .orElseThrow(() -> new ProvenanceNotFoundException(id));
    }
    
    public List<ProvenanceRecord> getProvenanceByRecordId(UUID recordId) {
        return provenanceRepository.findByArchiveRecordId(recordId);
    }
}
