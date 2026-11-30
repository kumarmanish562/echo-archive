package com.echoarchive.organization.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for organization invitation
 */
@Entity
@Table(name = "organization_invitations")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationInvitationEntity {
    
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;
    
    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;
    
    @Column(name = "invited_email", nullable = false, length = 255)
    private String invitedEmail;
    
    @Column(name = "role_id", nullable = false)
    private UUID roleId;
    
    @Column(name = "token_hash", nullable = false, length = 255)
    private String tokenHash;
    
    @Column(name = "status", nullable = false, length = 30)
    private String status;
    
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
    
    @Column(name = "accepted_by")
    private UUID acceptedById;
    
    @Column(name = "created_by", nullable = false)
    private UUID createdById;
    
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}