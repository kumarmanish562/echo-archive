package com.echoarchive.identity.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for user profile
 */
@Entity
@Table(name = "users", uniqueConstraints = {
    @UniqueConstraint(columnNames = "email")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileEntity {
    
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;
    
    @Column(name = "display_name", length = 150)
    private String displayName;
    
    @Column(name = "email", nullable = false, length = 255)
    private String email;
    
    @Column(name = "preferred_language", length = 20)
    private String preferredLanguage;
    
    @Column(name = "status", nullable = false, length = 30)
    private String status;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
    
    @Column(name = "last_login_at")
    private Instant lastLoginAt;
}