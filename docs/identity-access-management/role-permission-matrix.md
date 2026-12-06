# Role-Permission Matrix

## Platform Roles

| Role | Permissions | Description |
|------|-------------|-------------|
| PLATFORM_ADMIN | All | Full platform administration |
| PLATFORM_SUPPORT | ORGANIZATION_VIEW, audit access | Limited support access |
| PUBLIC_USER | None | Basic authenticated access |

## Organization Roles

| Role | Permissions | Description |
|------|-------------|-------------|
| OWNER | All | Full organization administration |
| ORG_ADMIN | Member management, settings, all collections | Manage organization |
| ARCHIVE_MANAGER | Archive operations, review records | Manage archives |
| RESEARCHER | View permitted collections | Research access |
| CONTRIBUTOR | Submit records to permitted collections | Contribute content |
| COMMUNITY_REVIEWER | Review assigned submissions | Review content |

## Collection Permissions

| Permission | Description | Default Roles |
|------------|-------------|---------------|
| COLLECTION_VIEW | View collection contents | RESEARCHER, CONTRIBUTOR, COMMUNITY_REVIEWER |
| COLLECTION_CREATE | Create new records | ARCHIVE_MANAGER, CONTRIBUTOR |
| COLLECTION_UPDATE | Edit existing records | ARCHIVE_MANAGER |
| COLLECTION_DELETE | Delete records | ARCHIVE_MANAGER, OWNER |
| COLLECTION_MANAGE_MEMBERS | Manage collection access | ARCHIVE_MANAGER, OWNER |
| COLLECTION_SUBMIT_RECORD | Submit new records | CONTRIBUTOR |
| COLLECTION_REVIEW_RECORD | Review submissions | COMMUNITY_REVIEWER, ARCHIVE_MANAGER |
| COLLECTION_PUBLISH_RECORD | Publish to public | ARCHIVE_MANAGER, OWNER |

## Permission Inheritance

```
OWNER
├── ORG_ADMIN
│   ├── ARCHIVE_MANAGER
│   │   ├── RESEARCHER
│   │   └── CONTRIBUTOR
│   └── COMMUNITY_REVIEWER
└── ARCHIVE_MANAGER (independent)
```

## Implementation

### Database Schema

```sql
-- Role table
CREATE TABLE roles (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(50) UNIQUE NOT NULL,
    scope VARCHAR(20) NOT NULL,
    description TEXT
);

-- Permission table
CREATE TABLE permissions (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(50) UNIQUE NOT NULL,
    description TEXT
);

-- Role-permission mapping
CREATE TABLE role_permissions (
    role_id UUID REFERENCES roles(id),
    permission_id UUID REFERENCES permissions(id),
    UNIQUE(role_id, permission_id)
);
```

### Sample Data

```sql
-- Platform roles
INSERT INTO roles (name, code, scope, description) VALUES
    ('Platform Administrator', 'PLATFORM_ADMIN', 'PLATFORM', 'Platform-wide administration'),
    ('Platform Support', 'PLATFORM_SUPPORT', 'PLATFORM', 'Platform support access'),
    ('Public User', 'PUBLIC_USER', 'PLATFORM', 'Basic authenticated access');

-- Organization roles
INSERT INTO roles (name, code, scope, description) VALUES
    ('Owner', 'OWNER', 'ORGANIZATION', 'Full organization administration'),
    ('Administrator', 'ORG_ADMIN', 'ORGANIZATION', 'Manage organization'),
    ('Archive Manager', 'ARCHIVE_MANAGER', 'ORGANIZATION', 'Manage archives'),
    ('Researcher', 'RESEARCHER', 'ORGANIZATION', 'Research access'),
    ('Contributor', 'CONTRIBUTOR', 'ORGANIZATION', 'Contribute content'),
    ('Community Reviewer', 'COMMUNITY_REVIEWER', 'ORGANIZATION', 'Review submissions');

-- Permissions
INSERT INTO permissions (name, code, description) VALUES
    ('View Collection', 'COLLECTION_VIEW', 'Read collection'),
    ('Create Collection', 'COLLECTION_CREATE', 'Create collections'),
    ('Update Collection', 'COLLECTION_UPDATE', 'Modify collections'),
    ('Delete Collection', 'COLLECTION_DELETE', 'Delete collections'),
    ('Manage Collection Members', 'COLLECTION_MANAGE_MEMBERS', 'Manage access'),
    ('Submit Record', 'COLLECTION_SUBMIT_RECORD', 'Submit records'),
    ('Review Record', 'COLLECTION_REVIEW_RECORD', 'Review records'),
    ('Publish Record', 'COLLECTION_PUBLISH_RECORD', 'Publish records'),
    ('Manage Organization Members', 'ORGANIZATION_MANAGE_MEMBERS', 'Manage members'),
    ('Manage Organization Settings', 'ORGANIZATION_MANAGE_SETTINGS', 'Manage settings'),
    ('View Organization', 'ORGANIZATION_VIEW', 'View organization');

-- Assign permissions to roles
-- OWNER gets all permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p WHERE r.code = 'OWNER';

-- ORG_ADMIN gets manage permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p 
WHERE r.code = 'ORG_ADMIN' AND p.code IN (
    'COLLECTION_VIEW', 'COLLECTION_UPDATE', 'COLLECTION_SUBMIT_RECORD',
    'ORGANIZATION_MANAGE_MEMBERS', 'ORGANIZATION_MANAGE_SETTINGS', 'ORGANIZATION_VIEW'
);

-- ARCHIVE_MANAGER gets archive permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p 
WHERE r.code = 'ARCHIVE_MANAGER' AND p.code IN (
    'COLLECTION_VIEW', 'COLLECTION_UPDATE', 'COLLECTION_SUBMIT_RECORD',
    'COLLECTION_REVIEW_RECORD', 'ORGANIZATION_VIEW'
);

-- RESEARCHER gets view permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p 
WHERE r.code = 'RESEARCHER' AND p.code IN ('COLLECTION_VIEW', 'ORGANIZATION_VIEW');

-- CONTRIBUTOR gets submit permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p 
WHERE r.code = 'CONTRIBUTOR' AND p.code IN ('COLLECTION_VIEW', 'COLLECTION_SUBMIT_RECORD', 'ORGANIZATION_VIEW');

-- COMMUNITY_REVIEWER gets review permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p 
WHERE r.code = 'COMMUNITY_REVIEWER' AND p.code IN ('COLLECTION_VIEW', 'COLLECTION_REVIEW_RECORD', 'ORGANIZATION_VIEW');
```

## API Access Control

### Organization-Level

```java
@GetMapping("/organizations/{id}")
@PreAuthorize("hasPermission(#id, 'ORGANIZATION_VIEW')")
public OrganizationResponse getOrganization(@PathVariable UUID id) {
    return organizationService.getOrganization(id);
}

@PostMapping("/organizations/{id}/members")
@PreAuthorize("hasPermission(#id, 'ORGANIZATION_MANAGE_MEMBERS')")
public OrganizationMemberResponse[] listMembers(@PathVariable UUID id) {
    return organizationService.listMembers(id);
}
```

### Collection-Level

```java
@GetMapping("/collections/{id}")
@PreAuthorize("hasPermission(#id, 'COLLECTION_VIEW')")
public CollectionResponse getCollection(@PathVariable UUID id) {
    return collectionService.getCollection(id);
}

@PostMapping("/collections/{id}/records")
@PreAuthorize("hasPermission(#id, 'COLLECTION_SUBMIT_RECORD')")
public RecordResponse submitRecord(@PathVariable UUID id, @RequestBody RecordRequest request) {
    return collectionService.submitRecord(id, request);
}
```

## Testing

### Role-Based Access Test

```java
@Test
void ownerCanManageOrganization() {
    var owner = createMembership(OWNER);
    assertTrue(hasPermission(owner.getRoleId(), "ORGANIZATION_MANAGE_MEMBERS"));
}

@Test
void contributorCannotDeleteCollection() {
    var contributor = createMembership(CONTRIBUTOR);
    assertFalse(hasPermission(contributor.getRoleId(), "COLLECTION_DELETE"));
}

@Test
void researcherCannotSubmitRecord() {
    var researcher = createMembership(RESEARCHER);
    assertFalse(hasPermission(researcher.getRoleId(), "COLLECTION_SUBMIT_RECORD"));
}
```

### Integration Test

```java
@Test
void unauthorizedUserCannotAccessOrganization() {
    var nonMember = UUID.randomUUID();
    
    mockMvc.perform(get("/api/v1/organizations/{id}", orgId)
            .with(user(nonMember)))
        .andExpect(status().isForbidden());
}
```

## Best Practices

### 1. Deny by Default
- Always deny access unless explicitly permitted
- Audit missing permissions

### 2. Role Naming
- Use clear, descriptive role names
- Follow consistent naming convention
- Document role purposes

### 3. Permission Granularity
- Fine-grained permissions for security
- Combine permissions for convenience
- Review permissions periodically

### 4. Audit Trail
- Log all authorization decisions
- Track permission changes
- Monitor unauthorized access attempts