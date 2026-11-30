package com.echoarchive.identity.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for user identity
 */
@Entity
@Table(name = "user_identities", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"provider", "provider_subject"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserIdentityEntity {
    
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;
    
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    
    @Column(name = "provider", nullable = false, length = 50)
    private String provider;
    
    @Column(name = "provider_subject", nullable = false, length = 255)
    private String providerSubject;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}