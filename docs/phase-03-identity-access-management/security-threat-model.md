# Security Threat Model

## Attack Vectors

### 1. Authentication Attacks

| Attack | Mitigation |
|--------|------------|
| Password brute-force | Keycloak rate limiting, account lockout |
| Token theft | HTTPS only, short-lived tokens, token revocation |
| Session hijacking | HttpOnly cookies, secure flag |
| Replay attacks | Nonce validation, timestamp checks |
| Man-in-the-middle | TLS 1.3, HSTS headers |

### 2. Authorization Attacks

| Attack | Mitigation |
|--------|------------|
| IDOR (Insecure Direct Object Reference) | Resource ownership validation on every request |
| Privilege escalation | Permission checks before role changes |
| Cross-tenant access | Organization boundary enforcement |
| Role bypass | Server-side validation only, never trust client |

### 3. API Attacks

| Attack | Mitigation |
|--------|------------|
| SQL Injection | Parameterized queries, JPA entities |
| XSS (Cross-Site Scripting) | Input validation, output encoding |
| CSRF | Stateless API (no cookies), CSRF tokens where needed |
| API abuse | Rate limiting, request validation |
| Denial of Service | Rate limiting, circuit breakers |

### 4. Data Attacks

| Attack | Mitigation |
|--------|------------|
| Data exfiltration | Audit logging, access monitoring |
| Unauthorized data access | RBAC, resource-level permissions |
| Sensitive data exposure | Field-level masking, access control |
| insecure storage | Encryption at rest, environment variables |

## Security Controls

### 1. Authentication Controls

- Keycloak for identity management
- JWT tokens with short expiration (5 minutes)
- Refresh tokens for session management
- PKCE for public clients
- MFA foundation for privileged accounts

### 2. Authorization Controls

- RBAC at organization level
- Resource-level permissions for collections
- Permission validation on every API call
- Organization boundary enforcement
- Audit logging for sensitive operations

### 3. Data Protection Controls

- Passwords never stored in database
- TLS for all communications
- Environment variables for secrets
- Database encryption at rest (PostgreSQL)
- Secure token storage (Expo SecureStore for mobile)

### 4. Monitoring Controls

- Audit logging for all administrative actions
- Security event monitoring
- Failed login attempts tracking
- Unauthorized access attempts logging
- Token validation failures logging

## Threat Examples

### Example 1: IDOR Attack

**Scenario:** Attacker tries to access another organization's data

```http
# Attacker's request
GET /api/v1/organizations/another-org-uuid
Authorization: Bearer attacker-token
```

**Mitigation:**
1. Backend validates organization ownership
2. Checks if user is member of organization
3. Returns 403 Forbidden

### Example 2: Privilege Escalation

**Scenario:** User tries to assign themselves OWNER role

```http
# Malicious request
PATCH /api/v1/organizations/org-uuid/members/self-member-uuid
Content-Type: application/json
Authorization: Bearer user-token

{
  "roleName": "OWNER"
}
```

**Mitigation:**
1. Permission check: user needs ORGANIZATION_MANAGE_MEMBERS
2. Additional check: only OWNER can assign OWNER role
3. Returns 403 Forbidden

### Example 3: Cross-Tenant Access

**Scenario:** Researcher from Organization A tries to access Organization B's collection

```http
# Attacker's request
GET /api/v1/collections/b-collection-uuid
Authorization: Bearer researcher-token
```

**Mitigation:**
1. Verify collection ownership (Organization B)
2. Check if user is member of Organization B
3. Returns 403 Forbidden

## Security Checklist

### Authentication

- [ ] Keycloak configured with strong password policy
- [ ] PKCE enabled for all public clients
- [ ] Tokens validated on every request
- [ ] Token expiration enforced
- [ ] MFA enabled for privileged accounts

### Authorization

- [ ] RBAC implemented at all levels
- [ ] Resource-level permissions checked
- [ ] Organization boundaries enforced
- [ ] Permission changes logged
- [ ] Role hierarchy validated

### Data Protection

- [ ] Passwords never stored
- [ ] TLS for all communications
- [ ] Secrets in environment variables
- [ ] Database encryption at rest
- [ ] Audit logging enabled

### Monitoring

- [ ] Security events logged
- [ ] Failed login attempts tracked
- [ ] Unauthorized access attempts logged
- [ ] Token validation failures logged
- [ ] Administrative actions audited

## Vulnerability Scanning

### Static Analysis

- [ ] OWASP ZAP for API scanning
- [ ] SonarQube for code analysis
- [ ] Dependabot for dependency vulnerabilities

### Dynamic Analysis

- [ ] Penetration testing (before production)
- [ ] Security code review
- [ ] Threat modeling

## Incident Response

### Data Breach

1. **Contain:** Revoke compromised tokens, lock affected accounts
2. **Assess:** Identify affected data, scope of breach
3. **Remediate:** Patch vulnerability, strengthen controls
4. **Notify:** Inform affected users, regulatory bodies if required
5. **Learn:** Update threat model, improve monitoring

### Unauthorized Access

1. **Revoke:** Immediately revoke access
2. **Investigate:** Review audit logs, identify scope
3. **Remediate:** Fix root cause, improve controls
4. **Monitor:** Enhanced monitoring for affected resources