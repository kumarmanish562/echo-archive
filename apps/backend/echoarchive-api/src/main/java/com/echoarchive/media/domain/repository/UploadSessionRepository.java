package com.echoarchive.media.domain.repository;

import com.echoarchive.media.domain.model.UploadSession;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for upload session management
 */
public interface UploadSessionRepository {
    
    Optional<UploadSession> findById(UUID id);
    
    Optional<UploadSession> findBySessionKey(String sessionKey);
    
    List<UploadSession> findByOrganizationId(UUID organizationId);
    
    List<UploadSession> findByUploadedById(UUID userId);
    
    List<UploadSession> findByStatus(UploadSession.Status status);
    
    List<UploadSession> findExpiredSessions();
    
    UploadSession save(UploadSession session);
    
    void delete(UploadSession session);
}
