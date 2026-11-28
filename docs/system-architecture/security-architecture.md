# Security Architecture

## 1. Overview

This document outlines the comprehensive security architecture for EchoArchive, covering authentication, authorization, data protection, compliance, and security monitoring.

## 2. Security Principles

### 2.1 Core Security Principles

1. **Defense in Depth**: Multiple security layers across all architecture tiers
2. **Least Privilege**: Users and services granted minimal required permissions
3. **Default Deny**: All access denied unless explicitly permitted
4. **Secure by Default**: Security features enabled by default
5. **Audit and Traceability**: All security-relevant actions logged
6. **Regular Security Reviews**: Periodic security assessments and updates

### 2.2 Security by Design

- Security integrated into development lifecycle (SDLC)
- Security requirements in every user story
- Security testing automated in CI/CD
- Regular security training for developers

## 3. Authentication

### 3.1 Authentication Methods

#### User Authentication (JWT)

| Component | Implementation | Security Properties |
|-----------|----------------|---------------------|
| Token Type | JWT (RS256) | Asymmetric signing |
| Access Token | 24-hour expiry | Short-lived |
| Refresh Token | 7-day expiry | Rotated on use |
| Token Storage | HTTP-only cookies | XSS protection |
| Token Validation | Server-side | Offline validation |

**Token Structure**:
```json
{
  "header": {
    "alg": "RS256",
    "typ": "JWT"
  },
  "payload": {
    "sub": "user-id",
    "email": "user@example.com",
    "role": "curator",
    "orgId": "org-id",
    "permissions": ["read", "write"],
    "exp": 1705320000,
    "iat": 1705233600,
    "jti": "unique-token-id"
  },
  "signature": "RS256-signature"
}
```

**Token Endpoints**:
```
POST /api/v1/auth/login          - User login
POST /api/v1/auth/register       - User registration
POST /api/v1/auth/refresh        - Refresh tokens
POST /api/v1/auth/logout         - Token revocation
GET  /api/v1/auth/verify         - Token validation
```

#### API Key Authentication

| Component | Implementation |
|-----------|----------------|
| Key Format | `echo_{org}_{secret}` |
| Storage | Hashed with SHA-256 |
| Scopes | Read, write, admin |
| Revocation | Immediate |
| Rotation | Monthly recommendations |

### 3.2 Password Security

| Policy | Implementation |
|--------|----------------|
| Minimum Length | 12 characters |
| Complexity | Uppercase, lowercase, number, special |
| Password History | Last 5 passwords |
| Maximum Age | 90 days |
| Lockout | 5 failed attempts |
| Brute Force | Rate limiting + IP blocking |
| Compromised Check | HaveIBeenPwned API |

### 3.3 Multi-Factor Authentication

| Factor | Implementation |
|--------|----------------|
|TOTP | Google Authenticator, Authy |
|SMS | Phone number verification |
|Email | One-time passcodes |
|Hardware | YubiKey, Titan Key |

**MFA Requirements**:
- Required for organization owners
- Required for system administrators
- Optional but recommended for curators
- Not required for viewers

### 3.4 Session Management

| Feature | Implementation |
|---------|----------------|
| Session Timeout | 24 hours inactivity |
| Concurrent Sessions | 5 active sessions per user |
| Session Monitoring | Real-time dashboard |
| Remote Logout | Revoke all sessions |
| Device Fingerprinting | Browser fingerprinting |

## 4. Authorization

### 4.1 Access Control Model

#### Multi-Level Access Control

```
┌─────────────────────────────────────────────────────────────────────┐
│                      Access Control Model                          │
├─────────────────────────────────────────────────────────────────────┤
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │                    RBAC (Role-Based)                         │  │
│  │  - System roles (admin, moderator, support)                  │  │
│  │  - Organization roles (owner, admin, curator, viewer)        │  │
│  │  - Collection roles (owner, manager, editor, viewer)         │  │
│  │  - Record roles (owner, editor, viewer)                      │  │
│  └──────────────────────────────────────────────────────────────┘  │
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │                    ABAC (Attribute-Based)                    │  │
│  │  - User attributes (verified, member, premium)               │  │
│  │  - Resource attributes (public, embargoed, restricted)       │  │
│  │  - Context attributes (time, location, device)               │  │
│  └──────────────────────────────────────────────────────────────┘  │
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │                    PBAC (Policy-Based)                       │  │
│  │  - Custom policies (time-based, location-based)              │  │
│  │  - Dynamic permissions (context-aware)                       │  │
│  └──────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────┘
```

### 4.2 Permission Implementation

#### Permission Evaluation Flow

```
┌─────────────────────────────────────────────────────────────────────┐
│                      Permission Evaluation                         │
├─────────────────────────────────────────────────────────────────────┤
│  1. Check user authentication                                      │
│  2. Load user permissions (cached)                                │
│  3. Evaluate RBAC rules                                           │
│  4. Evaluate ABAC conditions                                      │
│  5. Check policy constraints                                      │
│  6. Log access decision                                           │
│  7. Grant/Deny access                                             │
└─────────────────────────────────────────────────────────────────────┘
```

#### Permission Cache Strategy

| Level | Cache | TTL | Refresh |
|-------|-------|-----|---------|
| User permissions | Redis | 1 hour | On change |
| Resource permissions | Redis | 30 min | On change |
| Policy evaluation | In-memory | 5 min | On change |

### 4.3 Permission Endpoints

```
GET    /api/v1/users/{userId}/permissions          - User permissions
GET    /api/v1/collections/{id}/permissions        - Collection permissions
POST   /api/v1/collections/{id}/permissions        - Grant permission
PUT    /api/v1/collections/{id}/permissions/{pid}  - Update permission
DELETE /api/v1/collections/{id}/permissions/{pid}  - Revoke permission

GET    /api/v1/access/validate                     - Validate permission
GET    /api/v1/access/permissions                  - User's permissions
```

## 5. Data Protection

### 5.1 Encryption

#### Encryption at Rest

| Data Type | Encryption | Key Management |
|-----------|------------|----------------|
| Database | AES-256 | AWS KMS |
| File Storage | AES-256 | AWS KMS |
| Cache | AES-128 | Application keys |
| Backups | AES-256 | Separate KMS key |

**Database Encryption**:
```sql
-- Field-level encryption example
SELECT pgp_sym_decrypt(encrypted_field, :encryption_key) FROM table;

-- Transparent data encryption (TDE)
ALTER SYSTEM SET encrypted_temp_files = on;
ALTER SYSTEM SET encryption_algorithm = AES256;
```

#### Encryption in Transit

| Protocol | Configuration |
|----------|---------------|
| TLS | 1.3 only |
| Certificate | ECC P-256 |
| Cipher Suites | TLS_AES_256_GCM_SHA384 |
| HSTS | Max-age=31536000 |
| OCSP Stapling | Enabled |

### 5.2 Data Classification

| Classification | Description | Handling |
|----------------|-------------|----------|
| Public | No restrictions | Standard access |
| Internal | Organization members | Authenticated access |
| Confidential | Sensitive content | Enhanced logging |
| Restricted | Legal/privacy | MFA required, audit trail |

### 5.3 Data Masking

| Field Type | Masking Rule |
|------------|--------------|
| Email | j***@example.com |
| Phone | (123) ***-**** |
| SSN | ***-**-**** |
| Credit Card | **** **** **** 1234 |

## 6. API Security

### 6.1 API Gateway Security

| Feature | Implementation |
|---------|----------------|
| Rate Limiting | 100 req/min per user |
| Request Validation | OpenAPI schema validation |
| Input Sanitization | OWASP Java Encoder |
| SQL Injection Protection | Parameterized queries |
| XSS Protection | Context-aware encoding |
| CSRF Protection | Synchronizer token |

### 6.2 API Security Headers

```
Content-Security-Policy: default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'
X-Content-Type-Options: nosniff
X-Frame-Options: DENY
X-XSS-Protection: 1; mode=block
Strict-Transport-Security: max-age=31536000; includeSubDomains
Referrer-Policy: strict-origin-when-cross-origin
Cache-Control: no-store
```

### 6.3 API Authentication Middleware

```java
// Security filter implementation
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    
    @Override
    protected void doFilterInternal(HttpServletRequest request, 
                                   HttpServletResponse response,
                                   FilterChain filterChain) {
        String header = request.getHeader("Authorization");
        
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            
            try {
                // Validate token
                Claims claims = jwtService.validateToken(token);
                
                // Set authentication context
                UsernamePasswordAuthenticationToken auth = 
                    new UsernamePasswordAuthenticationToken(
                        claims.getSubject(), null, 
                        extractAuthorities(claims));
                
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (Exception e) {
                // Token invalid
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
        }
        
        filterChain.doFilter(request, response);
    }
}
```

## 7. Database Security

### 7.1 Database Access Control

#### Row-Level Security (RLS)

```sql
-- Enable RLS on records table
ALTER TABLE record_schema.records ENABLE ROW LEVEL SECURITY;

-- Policy: Users can only see their organization's records
CREATE POLICY org_records_policy ON record_schema.records
    USING (organization_id IN (
        SELECT organization_id 
        FROM organization_schema.organization_members 
        WHERE user_id = current_user_id() 
        AND is_active = true
    ));

-- Policy: Public records are accessible by all
CREATE POLICY public_records_policy ON record_schema.records
    USING (is_public = true AND status = 'published');
```

#### Column-Level Security

```sql
-- Create view with masked sensitive data
CREATE VIEW record_schema.public_records_view AS
SELECT 
    record_id,
    title,
    description,
    -- Mask sensitive fields
    CASE 
        WHEN user_id = current_user_id() THEN contact_email
        ELSE '***@***.***'
    END as contact_email
FROM record_schema.records;
```

### 7.2 Database Audit Logging

```sql
-- Audit trigger for sensitive tables
CREATE OR REPLACE FUNCTION record_schema.audit_trigger()
RETURNS TRIGGER AS $$
BEGIN
    INSERT INTO audit_schema.audit_log (
        user_id,
        organization_id,
        action,
        action_category,
        resource_type,
        resource_id,
        previous_state,
        current_state
    ) VALUES (
        current_user_id(),
        NEW.organization_id,
        TG_OP,
        'record',
        'record',
        NEW.record_id,
        CASE WHEN TG_OP = 'UPDATE' THEN row_to_json(OLD)::jsonb END,
        CASE WHEN TG_OP != 'DELETE' THEN row_to_json(NEW)::jsonb END
    );
    
    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    ELSE
        RETURN NEW;
    END IF;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER record_audit_trigger
    AFTER INSERT OR UPDATE OR DELETE ON record_schema.records
    FOR EACH ROW EXECUTE FUNCTION record_schema.audit_trigger();
```

## 8. File and Media Security

### 8.1 S3 Security

| Feature | Implementation |
|---------|----------------|
| Bucket Policy | Deny non-HTTPS |
| Object ACL | Private by default |
| MFA Delete | Enabled |
| Versioning | Enabled |
| Logging | CloudTrail enabled |

**Bucket Policy**:
```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Sid": "DenyInsecureConnections",
      "Effect": "Deny",
      "Principal": "*",
      "Action": "s3:*",
      "Condition": {
        "Bool": {"aws:SecureTransport": "false"}
      }
    },
    {
      "Sid": "DenyNonEncryptedObjects",
      "Effect": "Deny",
      "Principal": "*",
      "Action": "s3:PutObject",
      "Condition": {
        "StringNotEquals": {"s3:x-amz-server-side-encryption": "AES256"}
      }
    }
  ]
}
```

### 8.2 Media Processing Security

| Threat | Mitigation |
|--------|------------|
| Malicious file upload | File type validation, size limits |
| Buffer overflow | Memory-safe processing libraries |
| Path traversal | Path sanitization, chroot |
| XSS in media | Content-Type validation |
| CVE exploits | Regular dependency updates |

## 9. Compliance

### 9.1 GDPR Compliance

| Requirement | Implementation |
|-------------|----------------|
| Data subject rights | Self-service portal |
| Right to access | Export functionality |
| Right to rectification | Edit capabilities |
| Right to erasure | Hard delete on request |
| Right to portability | Data export in JSON |
| Consent management | Explicit opt-in |
| Data protection officer | DPO contact info |
| breach notification | 72-hour SLA |

**Data Subject Rights Endpoints**:
```
POST /api/v1/users/{id}/export      - Data export
POST /api/v1/users/{id}/delete      - Account deletion
POST /api/v1/users/{id}/correction  - Data correction
```

### 9.2 CCPA Compliance

| Requirement | Implementation |
|-------------|----------------|
| Notice at collection | Privacy policy |
| Opt-out mechanism | "Do Not Sell" link |
| Data access | Self-service export |
| Data deletion | Account deletion |
| Non-discrimination | Equal service |

### 9.3 Security Certifications

| Certification | Status | Target |
|---------------|--------|--------|
| SOC 2 Type II | In Progress | Q2 2025 |
| ISO 27001 | Planned | Q4 2025 |
| HIPAA | Not applicable | N/A |
| PCI DSS | Not applicable | N/A |

## 10. Security Monitoring

### 10.1 Security Information & Event Management (SIEM)

#### Log Collection

| Log Type | Destination | Retention |
|----------|-------------|-----------|
| Access logs | Elasticsearch | 30 days |
| Audit logs | PostgreSQL + S3 | 7 years |
| Security events | SIEM platform | 1 year |
| Error logs | Sentry | 90 days |

#### Security Events to Monitor

| Event Type | Severity | Action |
|------------|----------|--------|
| Failed login attempts | Low | Log, rate limit |
| Successful brute force | Medium | Alert, lockout |
| Privilege escalation | High | Alert, investigate |
| Data export large | Medium | Log, notify |
| API abuse | High | Block, investigate |
| Unauthorized access | Critical | Immediate response |

### 10.2 Intrusion Detection

#### Behavioral Anomaly Detection

| Metric | Threshold | Action |
|--------|-----------|--------|
| Failed logins/minute | 10 | Temporary lockout |
| Failed logins/hour | 50 | IP blocking |
| API requests/minute | 1000 | Rate limiting |
| Data exports/day | 100 | Manual review |
| Permission changes/hour | 20 | Alert admin |

### 10.3 Security Alerting

#### Alert Channels

| Severity | Channel | Response Time |
|----------|---------|---------------|
| Critical | PagerDuty + SMS | Immediate |
| High | Slack + Email | 15 minutes |
| Medium | Slack | 1 hour |
| Low | Email | 24 hours |

#### Alert Examples

```yaml
# Security alert rules
- name: FailedLoginThreshold
  expression: rate(failed_logins[5m]) > 10
  severity: medium
  message: "High failed login rate detected"
  actions:
    - rate_limit_ip
    - send_slack_alert

- name: PrivilegeEscalation
  expression: audit_log{action="permission_changed", permission_type="admin"} > 0
  severity: critical
  message: "Privilege escalation attempt detected"
  actions:
    - immediate_alert
    - send_pagerduty

- name: LargeDataExport
  expression: export_size_bytes > 1000000000
  severity: high
  message: "Large data export detected (>1GB)"
  actions:
    - notify_security_team
```

## 11. Incident Response

### 11.1 Security Incident Classification

| Category | Examples | Response Time |
|----------|----------|---------------|
| Critical | Data breach, Ransomware | Immediate |
| High | Unauthorized access, SQL injection | 1 hour |
| Medium | Suspicious activity, Policy violation | 4 hours |
| Low | Minor policy violation | 24 hours |

### 11.2 Incident Response Procedures

#### Breach Response

```
1. Containment: Isolate affected systems
2. Eradication: Remove malicious code
3. Recovery: Restore from clean backup
4. Post-incident: Root cause analysis
5. Notification: Affected parties and regulators
```

#### Phishing Response

```
1. Identify: Report and verify phishing email
2. Contain: Block sender and links
3. Educate: Notify affected users
4. Improve: Update detection rules
```

### 11.3 Security Escalation

| Level | Contact | On-Call |
|-------|---------|---------|
| L1 | Security Operations Center | 24/7 |
| L2 | Security Engineer | Business hours |
| L3 | Security Architect | Emergency |
| L4 | CISO | Critical incidents |

## 12. Development Security

### 12.1 Secure Development Practices

#### Code Security

| Practice | Implementation |
|----------|----------------|
| Code reviews | Required for all PRs |
| Security scanning | Snyk,OWASP ZAP |
| Dependency scanning | Dependabot, Renovate |
| Secret scanning | GitGuardian |
| Static analysis | SonarQube |

#### CI/CD Security

| Stage | Security Check |
|-------|----------------|
| Build | Dependency vulnerability scan |
| Test | SAST with SonarQube |
| Deploy | secrets scan, permission check |
| Production | Penetration testing |

### 12.2 Secret Management

| Tool | Implementation |
|------|----------------|
| Secrets Storage | AWS Secrets Manager |
| Secrets Rotation | Automated (90 days) |
| Secrets in Code | Never - use environment variables |
| Secrets in Logs | Masking enabled |

## 13. Physical Security

### 13.1 Data Center Security

| Feature | AWS Implementation |
|---------|-------------------|
| Facility Security | SOC 2 compliant data centers |
| Network Security | VPC, Security Groups |
| Access Control | IAM roles, MFA |
| Monitoring | CloudTrail, GuardDuty |

### 13.2 Cloud Security

| Service | Implementation |
|---------|----------------|
| IAM | Least privilege roles |
| KMS | Encryption key management |
| Shield | DDoS protection |
| WAF | Web application firewall |
| GuardDuty | Threat detection |

## 14. Security Testing

### 14.1 Automated Security Testing

| Test Type | Tool | Frequency |
|-----------|------|-----------|
| Dependency scan | Snyk | Every commit |
| SAST | SonarQube | Every commit |
| DAST | OWASP ZAP | Daily |
| Secret scan | GitGuardian | Every commit |
| Penetration test | Manual | Quarterly |

### 14.2 Security Test Cases

| Test Category | Test Cases |
|---------------|------------|
| Authentication | Login, MFA, session management |
| Authorization | RBAC, ABAC, permission checks |
| Input Validation | SQL injection, XSS, command injection |
| Data Protection | Encryption, masking, access control |
| API Security | Rate limiting, authentication, validation |

---

**Version**: 1.0  
**Last Updated**: December 28, 2026  
**Next Review**: January 5, 2027
