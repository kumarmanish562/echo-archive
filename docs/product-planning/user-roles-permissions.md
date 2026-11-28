# User Roles & Permissions

## 1. Overview

This document defines the complete role hierarchy, permissions matrix, and access control model for EchoArchive.

## 2. Role Hierarchy

### 2.1 System Level
```
System Administrator
└── Platform Moderator
    └── Support Agent
```

### 2.2 Organization Level
```
Organization Owner
└── Organization Administrator
    ├── Curator
    ├── Researcher
    ├── Contributor
    └── Viewer
```

### 2.3 Collection Level
```
Collection Owner
└── Collection Manager
    ├── Collection Editor
    └── Collection Viewer
```

### 2.4 Record Level
```
Record Owner
└── Record Editor
    └── Record Viewer
```

## 3. System Roles

### 3.1 System Administrator

**Permissions:**
- Full access to all system functions
- User management (create, edit, delete any user)
- Organization management (create, edit, delete any organization)
- Platform configuration
- System monitoring and logging
- Security configuration
- Backup and recovery operations
- API management
- Feature flag management
- System health monitoring

**Capabilities:**
- Access all dashboards and reports
- Perform maintenance tasks
- Override any access control
- Manage system-wide settings
- Audit any user activity

### 3.2 Platform Moderator

**Permissions:**
- User management (suspend, ban users)
- Content moderation (review reported content)
- Policy enforcement
- User support coordination
- Report generation
- Badge and reputation management
- Comment management

**Capabilities:**
- Access moderation dashboard
- Review content flags and reports
- Manage user warnings and suspensions
- View all platform content for moderation
- Generate moderation reports

### 3.3 Support Agent

**Permissions:**
- View user accounts and activity
- Access support tickets
- Update ticket status
- View organization subscription status
- Generate support reports
- Limited user impersonation (audit trail required)

**Capabilities:**
- Access support dashboard
- View user profile and activity
- Resolve support tickets
- Generate usage reports for users
- Access subscription and billing information (read-only)

## 4. Organization Roles

### 4.1 Organization Owner

**Permissions:**
- Edit organization profile
- Manage organization members and roles
- Manage organization subscriptions and billing
- Delete organization
- Transfer organization ownership
- Configure organization settings
- Manage organization API keys
- Audit organization activity

**Capabilities:**
- Create collections within organization
- Assign organization roles to members
- Upgrade/downgrade organization plan
- Configure organization-wide settings
- Access all organization data and analytics
- Export organization data

### 4.2 Organization Administrator

**Permissions:**
- Edit organization profile
- Manage organization members and roles (excluding owners)
- Configure organization settings
- Audit organization activity
- Manage organization API keys
- Create and manage collections

**Capabilities:**
- Add/remove organization members
- Assign roles to members
- Configure organization settings
- Create and manage collections
- Access organization analytics
- Export organization data (read-only)

### 4.3 Curator

**Permissions:**
- Create collections
- Create, edit, delete archive records
- Manage media uploads
- Configure record workflows
- Approve records for publication
- Manage collection metadata
- Import/export records

**Capabilities:**
- Build and organize collections
- Curate content for publication
- Review and approve records
- Manage collection structure
- Configure record templates
- Export collection data

### 4.4 Researcher

**Permissions:**
- View all public and organization content
- Create personal collections
- Save searches and filters
- Export search results
- Create bookmarks and tags
- View analytics and reports
- Access historical versions

**Capabilities:**
- Search and browse content
- Create personal collections
- Save and organize content
- Run custom reports
- Export content for research
- Access research tools

### 4.5 Contributor

**Permissions:**
- Create archive records in assigned collections
- Upload media to assigned collections
- Edit own records
- View assigned collections
- Submit records for review

**Capabilities:**
- Upload and create content
- Edit personal records
- View assigned collections
- Submit content for approval
- Access upload tools and templates

### 4.6 Viewer

**Permissions:**
- View public and assigned content
- View collection metadata
- View approved records
- View media thumbnails (when permitted)
- Access public search

**Capabilities:**
- Browse collections
- View records and media
- Search public content
- Access public statistics

## 5. Collection Roles

### 5.1 Collection Owner

**Permissions:**
- Edit collection metadata
- Delete collection
- Transfer collection ownership
- Manage collection members and roles
- Configure collection settings
- Approve records in collection
- Move collection between organizations (with ownership approval)

**Capabilities:**
- Manage collection structure
- Configure collection access
- Assign roles to members
- Approve content for publication
- Configure collection workflows

### 5.2 Collection Manager

**Permissions:**
- Edit collection metadata
- Manage collection members and roles (excluding owners)
- Approve records in collection
- Configure collection settings
- Archive collection

**Capabilities:**
- Manage collection structure
- Assign roles to members
- Approve content for publication
- Configure collection settings
- Archive collection content

### 5.3 Collection Editor

**Permissions:**
- Create archive records in collection
- Edit records in collection
- Upload media to collection
- Delete own records
- Move records between collections (with permissions)

**Capabilities:**
- Create and edit content
- Upload and manage media
- Manage personal contributions
- Collaborate on collection content

### 5.4 Collection Viewer

**Permissions:**
- View collection metadata
- View approved records in collection
- View media in collection (when permitted)

**Capabilities:**
- Browse collection content
- View records and media
- Access public collection information

## 6. Record Roles

### 6.1 Record Owner

**Permissions:**
- Edit record metadata and content
- Delete record
- Transfer record ownership
- Manage record permissions
- Configure record workflows
- Approve record state transitions
- Export record data

**Capabilities:**
- Full control over record
- Configure record access
- Manage record lifecycle
- Export record content

### 6.2 Record Editor

**Permissions:**
- Edit record metadata
- Edit record content
- Upload media to record
- Edit record relationships
- Request record state transitions

**Capabilities:**
- Update record information
- Add/remove media
- Manage record relationships
- Request state changes

### 6.3 Record Viewer

**Permissions:**
- View record metadata
- View record content
- View media in record (when permitted)
- View record history and versions

**Capabilities:**
- View record information
- Access record content
- View version history

## 7. Permissions Matrix

| Permission | System Admin | Platform Mod | Support | Org Owner | Org Admin | Curator | Researcher | Contributor | Viewer | Col Owner | Col Manager | Col Editor | Col Viewer | Rec Owner | Rec Editor | Rec Viewer |
|------------|--------------|--------------|---------|-----------|-----------|---------|------------|-------------|--------|-----------|-------------|------------|------------|-----------|------------|------------|
| **System Level** |
| Access system dashboard | ✓ | | | | | | | | | | | | | | | |
| Manage users | ✓ | ✓ | | | | | | | | | | | | | | |
| Manage organizations | ✓ | | | | | | | | | | | | | | | |
| Configure system settings | ✓ | | | | | | | | | | | | | | | |
| Manage features/flags | ✓ | | | | | | | | | | | | | | | |
| **Organization Level** |
| Create collections | ✓ | ✓ | ✓ | | | | | | | | | | | | | |
| Manage members | ✓ | | | ✓ | ✓ | | | | | | | | | | | |
| Manage billing | ✓ | | | ✓ | | | | | | | | | | | | |
| Edit org profile | ✓ | ✓ | | ✓ | ✓ | | | | | | | | | | | |
| **Collection Level** |
| Create records | ✓ | ✓ | ✓ | | | ✓ | | ✓ | | | | | | | | |
| Edit records | ✓ | ✓ | ✓ | | | ✓ | | | | | | ✓ | | ✓ | ✓ | |
| Delete records | ✓ | ✓ | ✓ | | | ✓ | | | | | | ✓ | | ✓ | | |
| Approve records | ✓ | ✓ | ✓ | | | ✓ | | | | | ✓ | | | ✓ | | |
| Manage collection | ✓ | ✓ | ✓ | | | ✓ | | | | ✓ | ✓ | | | | | |
| **Record Level** |
| Edit metadata | ✓ | | | | | | | | | | | | | ✓ | ✓ | |
| Edit content | ✓ | | | | | | | | | | | | | ✓ | ✓ | |
| Delete record | ✓ | | | | | | | | | | | | | ✓ | | |
| View record | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| **Media Level** |
| Upload media | ✓ | ✓ | ✓ | | | ✓ | | ✓ | | | | ✓ | | ✓ | ✓ | |
| Process media | ✓ | | | | | ✓ | | | | | | | | | | |
| Delete media | ✓ | ✓ | ✓ | | | ✓ | | | | | | | | ✓ | | |
| View media | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| **Search & Discovery** |
| Advanced search | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| Save searches | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| Create alerts | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| **Analytics & Reports** |
| View analytics | ✓ | | | ✓ | ✓ | ✓ | ✓ | | | ✓ | ✓ | | | ✓ | | |
| Export data | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | | | ✓ | ✓ | | | ✓ | ✓ | |
| Generate reports | ✓ | | | ✓ | ✓ | ✓ | ✓ | | | ✓ | ✓ | | | ✓ | | |
| **Audit & Compliance** |
| View audit logs | ✓ | | | ✓ | ✓ | | | | | ✓ | ✓ | | | ✓ | | |
| Export audit logs | ✓ | | | ✓ | ✓ | | | | | ✓ | ✓ | | | ✓ | | |
| **Miscellaneous** |
| API access | ✓ | | | ✓ | ✓ | | | | | | | | | ✓ | | |
| Webhook management | ✓ | | | ✓ | ✓ | | | | | | | | | ✓ | | |

## 8. Access Control Rules

### 8.1 Default Access Rules
- Users can always view their own profile
- Organization owners can view all organization data
- Collection owners can view all collection data
- Record owners can view all record data
- System administrators can override any access control

### 8.2 Visibility Rules
- **Draft records**: Only visible to creator and editors
- **In Review records**: Visible to reviewers and approvers
- **Approved records**: Visible to organization members
- **Published records**: Visible according to access level
- **Archived records**: Visible to administrators
- **Preserved records**: Visible to curators and above
- **Restricted records**: Visible only to authorized users

### 8.3 Inheritance Rules
- Collection permissions inherit to records by default
- Organization permissions can override collection permissions
- System permissions override all other permissions

## 9. Role Assignment Workflow

### 9.1 Organization Role Assignment
1. Organization owner/admin invites user via email
2. User accepts invitation
3. User is assigned initial role
4. Role can be modified by owner/admin

### 9.2 Collection Role Assignment
1. Collection owner invites user or assigns role
2. User receives notification
3. Role is assigned with specified permissions
4. Role can be modified by collection owner/manager

### 9.3 Record Role Assignment
1. Record owner assigns role to user
2. User receives notification
3. Role is assigned with specified permissions
4. Role can be modified by record owner

## 10. Special Permissions

### 10.1 Embargo Management
- Only organization owners and curators can set embargoes
- Embargoes can only be applied to unpublished records
- Embargo expiration automatically publishes record

### 10.2 Access Requests
- Users can request access to restricted content
- Requests require approval from content owner
- Approval notifications are sent to owner
- Request history is maintained

### 10.3 Temporal Permissions
- Permission can be set with start/end dates
- System automatically enables/disables permissions
- Audit trail maintained for permission changes

## 11. Role Management UI

### 11.1 Role Assignment Interface
- Role selection dropdown
- Multi-select for multiple roles
- Date range for temporary permissions
- Permission preview panel
- Bulk assignment options

### 11.2 Role Hierarchy Visualization
- Organizational chart view
- Permission tree display
- Visual inheritance indicators
- Conflict detection and warnings

## 12. Security Considerations

### 12.1 Role Privilege Escalation Prevention
- Role hierarchy enforced at code level
- Permission checks on all role modification endpoints
- Audit logging for all role changes
- MFA required for role escalation

### 12.2 Session Management
- Role-based session tokens
- Automatic session refresh
- Role change notification on next login
- Session termination on role removal

## 13. Future Enhancements

### 13.1 Planned Features
- Custom role creation
- Permission templates
- Role inheritance from groups
- Delegation of permissions
- Time-based role activation
- Geographic permission restrictions

### 13.2 Integration Features
- LDAP/Active Directory integration
- SAML SSO with role mapping
- OAuth 2.0 role claims
- SCIM provisioning

## 14. Version History

| Version | Date | Author | Changes |
|---------|------|--------|---------|
| 1.0 | 2024-12-15 | Platform Team | Initial draft |
