package com.echoarchive.evidence.domain.service;

import com.echoarchive.collection.domain.repository.AccessControlRepository;
import com.echoarchive.evidence.domain.exception.EvidenceNotFoundException;
import com.echoarchive.evidence.domain.model.Evidence;
import com.echoarchive.evidence.domain.repository.EvidenceRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service for evidence management
 */
@Service
@Transactional
public class EvidenceService {
    
    private final EvidenceRepository evidenceRepository;
    private final AccessControlRepository accessControlRepository;
    
    public EvidenceService(
        EvidenceRepository evidenceRepository,
        AccessControlRepository accessControlRepository
    ) {
        this.evidenceRepository = evidenceRepository;
        this.accessControlRepository = accessControlRepository;
    }
    
    public Evidence registerEvidence(UUID userId, UUID organizationId, UUID archiveRecordId, Evidence evidence) {
        if (!accessControlRepository.canUserCreateCollection(userId, organizationId)) {
            throw new AccessDeniedException("User does not have permission to add evidence for this organization");
        }
        
        evidence = Evidence.builder()
            .id(evidence.getId())
            .organizationId(organizationId)
            .archiveRecordId(archiveRecordId)
            .evidenceType(evidence.getEvidenceType())
            .title(evidence.getTitle())
            .description(evidence.getDescription())
            .mediaAssetId(evidence.getMediaAssetId())
            .externalSourceUrl(evidence.getExternalSourceUrl())
            .publisher(evidence.getPublisher())
            .author(evidence.getAuthor())
            .publicationDate(evidence.getPublicationDate())
            .referenceIdentifier(evidence.getReferenceIdentifier())
            .submittedBy(userId)
            .submittedAt(Instant.now())
            .build();
        
        return evidenceRepository.save(evidence);
    }
    
    public Evidence getEvidence(UUID id) {
        return evidenceRepository.findById(id)
            .orElseThrow(() -> new EvidenceNotFoundException(id));
    }
    
    public List<Evidence> getEvidenceByRecordId(UUID recordId) {
        return evidenceRepository.findByArchiveRecordId(recordId);
    }
}
