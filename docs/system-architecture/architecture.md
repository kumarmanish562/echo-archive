# System Architecture

## 1. Overview

EchoArchive follows a **modular monolith** architecture that can be gradually extracted into independent microservices as needed. This approach provides the benefits of microservices while maintaining development velocity and operational simplicity for the MVP.

### 1.1 Architecture Principles

- **Modularity First**: Clear domain boundaries with bounded contexts
- **Gradual Evolution**: Modular monolith → Microservices when needed
- **Testability**: Unit, integration, and end-to-end testing at every layer
- **Performance**: Caching, async processing, and query optimization
- **Security**: Defense in depth with layered security controls
- **Observability**: Comprehensive logging, metrics, and monitoring

### 1.2 Architecture Goals

- **Scalability**: Horizontal scaling capability for all stateless components
- **Resilience**: Circuit breakers, retries, and graceful degradation
- **Performance**: Sub-second response times for 95th percentile
- **Security**: Comprehensive security across all layers
- **Maintainability**: Clean code, documentation, and testing

## 2. High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                              Client Layer                                       │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  ┌──────────────────┐    │
│  │   Web App    │  │  Mobile App  │  │  API Clients │  │  Admin Tools     │    │
│  │ (React)      │  │ (React Native)│  │ (Third-party)│  │ (Internal)      │    │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘  └────────┬─────────┘    │
│         │                  │                  │                  │               │
│         └──────────────────┴──────────────────┴──────────────────┘               │
│                                    │                                             │
│                                    ▼                                             │
┌─────────────────────────────────────────────────────────────────────────────────┐
│                           API Gateway Layer                                      │
│  ┌─────────────────────────────────────────────────────────────────────────┐   │
│  │  Load Balancer → API Gateway (Kong/AWS ALB) → Rate Limiting → Auth      │   │
│  └─────────────────────────────────────────────────────────────────────────┘   │
│                                    │                                             │
│                                    ▼                                             │
┌─────────────────────────────────────────────────────────────────────────────────┐
│                        Modular Monolith Application                             │
│  ┌─────────────────────────────────────────────────────────────────────────┐   │
│  │                    Spring Boot Application                              │   │
│  │  ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐ │   │
│  │  │  User   │ │Org./Team│ │Collection│ │  Record │ │  Media  │ │  Search │ │   │
│  │  │ Module  │ │ Module  │ │ Module  │ │ Module  │ │ Module  │ │ Module  │ │   │
│  │  └────┬────┘ └────┬────┘ └────┬────┘ └────┬────┘ └────┬────┘ └────┬────┘ │   │
│  │       │           │           │           │           │           │       │   │
│  │       └───────────┴───────────┴───────────┴───────────┴───────────┘       │   │
│  │                                    │                                      │   │
│  │                                    ▼                                      │   │
│  │                    ┌─────────────────────┐                                │   │
│  │                    │     Domain Services │                                │   │
│  │                    │ - Workflow Engine   │                                │   │
│  │                    │ - Notification Bus  │                                │   │
│  │                    │ - Audit Logger      │                                │   │
│  │                    └─────────────────────┘                                │   │
│  └─────────────────────────────────────────────────────────────────────────┘   │
│                                    │                                             │
│  ┌─────────────────────────────────┬───────────────────────────────────────┐   │
│  │           Infrastructure Layer                                          │   │
│  │ ┌─────────┐ ┌─────────┐ ┌─────┴─────┐ ┌─────────┐ ┌─────────┐ ┌────────┐ │   │
│  │ │ PostgreSQL│ │  Redis  │ │  Elasticsearch│ │  Kafka  │ │  S3     │ │   │
│  │ │  (Primary)│ │ (Cache) │ │   (Search)│ │ (Events)│ │ (Media)  │ │   │
│  │ └─────────┘ └─────────┘ └───────────┘ └─────────┘ └─────────┘ │   │
│  │ ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐ │   │
│  │ │  CloudFront│ │  IAM    │ │  WAF    │ │  Shield │ │ CloudWatch│ │   │
│  │ └─────────┘ └─────────┘ └─────────┘ └─────────┘ └─────────┘ │   │
│  └───────────────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
                        ┌─────────────────────┐
                        │     Monitoring       │
                        │  Prometheus/Grafana │
                        │  AlertManager       │
                        └─────────────────────┘
```

## 3. Modular Monolith Structure

### 3.1 Domain Modules

Each domain module is self-contained with clear boundaries:

```
echo-archive/
├── echo-archive-user/                  # User management
│   ├── src/main/java/com/echoarchive/user/
│   │   ├── domain/                     # Domain models, aggregates
│   │   ├── service/                    # Domain services
│   │   ├── repository/                 # Repository interfaces
│   │   ├── api/                        # REST endpoints
│   │   └── infrastructure/             # JDBC, messaging
│   └── build.gradle
│
├── echo-archive-organization/          # Organization management
│   ├── src/main/java/com/echoarchive/organization/
│   │   ├── domain/
│   │   ├── service/
│   │   ├── repository/
│   │   ├── api/
│   │   └── infrastructure/
│   └── build.gradle
│
├── echo-archive-collection/            # Collection management
│   ├── src/main/java/com/echoarchive/collection/
│   │   ├── domain/
│   │   ├── service/
│   │   ├── repository/
│   │   ├── api/
│   │   └── infrastructure/
│   └── build.gradle
│
├── echo-archive-record/                # Archive record management
│   ├── src/main/java/com/echoarchive/record/
│   │   ├── domain/
│   │   ├── service/
│   │   ├── repository/
│   │   ├── api/
│   │   └── infrastructure/
│   └── build.gradle
│
├── echo-archive-media/                 # Media upload and processing
│   ├── src/main/java/com/echoarchive/media/
│   │   ├── domain/
│   │   ├── service/
│   │   ├── repository/
│   │   ├── api/
│   │   └── infrastructure/
│   └── build.gradle
│
├── echo-archive-search/                # Search functionality
│   ├── src/main/java/com/echoarchive/search/
│   │   ├── domain/
│   │   ├── service/
│   │   ├── repository/
│   │   ├── api/
│   │   └── infrastructure/
│   └── build.gradle
│
├── echo-archive-access/                # Access control and permissions
│   ├── src/main/java/com/echoarchive/access/
│   │   ├── domain/
│   │   ├── service/
│   │   ├── repository/
│   │   ├── api/
│   │   └── infrastructure/
│   └── build.gradle
│
├── echo-archive-audit/                 # Audit logging
│   ├── src/main/java/com/echoarchive/audit/
│   │   ├── domain/
│   │   ├── service/
│   │   ├── repository/
│   │   ├── api/
│   │   └── infrastructure/
│   └── build.gradle
│
├── echo-archive-notification/          # Notification system
│   ├── src/main/java/com/echoarchive/notification/
│   │   ├── domain/
│   │   ├── service/
│   │   ├── repository/
│   │   ├── api/
│   │   └── infrastructure/
│   └── build.gradle
│
├── echo-archive-core/                  # Shared cross-cutting concerns
│   ├── src/main/java/com/echoarchive/core/
│   │   ├── exception/                  # Custom exceptions
│   │   ├── security/                   # Security utilities
│   │   ├── audit/                      # Audit annotations
│   │   ├── validation/                 # Validation utilities
│   │   └── dto/                        # Shared DTOs
│   └── build.gradle
│
├── echo-archive-api-gateway/           # API gateway (future microservice)
│   └── src/main/java/com/echoarchive/gateway/
│
└── echo-archive-application/           # Application assembly
    └── src/main/java/com/echoarchive/
```

### 3.2 Module Dependencies

```
┌─────────────────────────────────────────────────────────────────────┐
│                        Module Dependency Map                         │
├─────────────────────────────────────────────────────────────────────┤
│  echo-archive-user            ───> echo-archive-core                │
│  echo-archive-organization    ───> echo-archive-core                │
│  echo-archive-collection      ───> echo-archive-core, echo-archive-user│
│  echo-archive-record          ───> echo-archive-core, echo-archive-collection│
│  echo-archive-media           ───> echo-archive-core, echo-archive-record│
│  echo-archive-search          ───> echo-archive-core, echo-archive-record│
│  echo-archive-access          ───> echo-archive-core, echo-archive-user│
│  echo-archive-audit           ───> echo-archive-core                │
│  echo-archive-notification    ───> echo-archive-core                │
└─────────────────────────────────────────────────────────────────────┘
```

### 3.3 Gradle Multi-Module Structure

```groovy
// settings.gradle
include 'echo-archive-application'
include 'echo-archive-core'
include 'echo-archive-user'
include 'echo-archive-organization'
include 'echo-archive-collection'
include 'echo-archive-record'
include 'echo-archive-media'
include 'echo-archive-search'
include 'echo-archive-access'
include 'echo-archive-audit'
include 'echo-archive-notification'
include 'echo-archive-integration-events'
```

## 4. Technology Stack

### 4.1 Backend Stack

| Component | Technology | Version | Purpose |
|-----------|------------|---------|---------|
| Language | Java | 21 | Primary programming language |
| Framework | Spring Boot | 3.2.x | Application framework |
| Build Tool | Gradle | 8.5 | Build and dependency management |
| Database | PostgreSQL | 16 | Primary data storage |
| Search | Elasticsearch | 8.11 | Full-text search and analytics |
| Cache | Redis | 7.2 | Caching and session storage |
| Messaging | Kafka | 3.6 | Event streaming and async processing |
| API Gateway | Kong | 3.6 | API management and routing |
| Containerization | Docker | 24.0 | Containerization |
| Orchestration | Kubernetes | 1.28+ | Container orchestration |
| Infrastructure | AWS | - | Cloud infrastructure |

### 4.2 Frontend Stack

| Component | Technology | Version | Purpose |
|-----------|------------|---------|---------|
| Framework | React | 18.2 | Web application framework |
| Language | TypeScript | 5.2 | Type-safe JavaScript |
| State Management | Redux Toolkit | 2.0 | State management |
| Routing | React Router | 6.21 | Client-side routing |
| Styling | CSS Modules + Tailwind | - | Styling approach |
| HTTP Client | Axios | 1.6 | HTTP client |
| UI Library | Custom Design System | - | Component library |
| Build Tool | Vite | 5.0 | Build tool and dev server |

### 4.3 Mobile Stack

| Component | Technology | Version | Purpose |
|-----------|------------|---------|---------|
| Framework | React Native | 0.73 | Mobile application framework |
| Language | TypeScript | 5.2 | Type-safe JavaScript |
| Navigation | Expo Router | 3.5 | Navigation |
| Local Storage | SQLite | 3.44 | Local database |
| State Management | Redux Toolkit | 2.0 | State management |
| Offline Sync | Custom | - | Offline synchronization |
| Build | Expo | 49 | Build and deployment |

## 5. Domain Model Overview

### 5.1 Core Domain Entities

```
User
├── Personal information
├── Authentication credentials
├── Preferences and settings
└── Permissions

Organization
├── Name and description
├── Owner and administrators
├── Members and roles
├── Plan and billing
└── Settings

Collection
├── Name and description
├── Parent collection (hierarchy)
├── Metadata (Dublin Core)
├── Permissions and access control
└── Records

Record
├── Metadata (Dublin Core)
├── Status and workflow
├── Collection association
├── Media attachments
├── Relationships to other records
└── Permissions

Media
├── File information
├── Technical metadata
├── Processing status
├── Access control
└── Record associations

AccessControl
├── Role assignment
├── Permission grants
├── Inheritance rules
└── Audit trail
```

### 5.2 Bounded Contexts

| Bounded Context | Core Entities | Key Use Cases |
|-----------------|---------------|---------------|
| User Context | User, Authentication, Session | User registration, login, profile management |
| Organization Context | Organization, Member, Role | Organization management, member onboarding |
| Collection Context | Collection, Folder, Permission | Collection CRUD, hierarchy management |
| Record Context | Record, Metadata, Status | Record creation, workflow, metadata management |
| Media Context | Media, ProcessingJob, Thumbnail | Media upload, processing, delivery |
| Search Context | SearchIndex, QueryLog | Search, recommendations, analytics |
| Access Context | Permission, AccessRequest, AuditLog | Access control, auditing, compliance |
| Notification Context | Notification, Subscription, Template | User notifications, alerts |

## 6. Security Architecture

### 6.1 Security Layers

```
┌─────────────────────────────────────────────────────────────────────┐
│                        Security Architecture                         │
├─────────────────────────────────────────────────────────────────────┤
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │                    Network Security                          │  │
│  │  - AWS VPC with public/private subnets                       │  │
│  │  - Security groups and network ACLs                          │  │
│  │  - DDoS protection (AWS Shield)                              │  │
│  │  - WAF for API protection                                    │  │
│  └──────────────────────────────────────────────────────────────┘  │
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │                    Transport Security                        │  │
│  │  - TLS 1.3 for all traffic                                   │  │
│  │  - Mutual TLS for service-to-service communication           │  │
│  │  - Certificate management (ACM)                              │  │
│  └──────────────────────────────────────────────────────────────┘  │
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │                    Application Security                      │  │
│  │  - JWT-based authentication                                  │  │
│  │  - OAuth 2.0 for third-party integrations                    │  │
│  │  - Role-based access control (RBAC)                          │  │
│  │  - Attribute-based access control (ABAC)                     │  │
│  │  - Input validation and sanitization                         │  │
│  │  - SQL injection prevention                                  │  │
│  │  - XSS protection                                            │  │
│  │  - CSRF protection                                           │  │
│  │  - Rate limiting                                             │  │
│  └──────────────────────────────────────────────────────────────┘  │
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │                    Data Security                             │  │
│  │  - AES-256 encryption at rest                                │  │
│  │  - TLS encryption in transit                                 │  │
│  │  - Database field-level encryption                           │  │
│  │  - Secret management (AWS Secrets Manager)                   │  │
│  └──────────────────────────────────────────────────────────────┘  │
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │                    Audit & Compliance                        │  │
│  │  - Comprehensive audit logging                               │  │
│  │  - Log retention and archiving                               │  │
│  │  - GDPR compliance features                                  │  │
│  │  - CCPA compliance features                                  │  │
│  └──────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────┘
```

### 6.2 Authentication Strategy

| Component | Method | Details |
|-----------|--------|---------|
| User Authentication | JWT | Access token (24h) + refresh token (7d) |
| API Authentication | API Keys | Scoped API keys per organization |
| Service-to-Service | Mutual TLS | mTLS for internal communication |
| Admin Access | MFA | Optional MFA for sensitive operations |
| Third-party | OAuth 2.0 | Standard OAuth 2.0 flows |

### 6.3 Authorization Strategy

| Level | Strategy | Implementation |
|-------|----------|----------------|
| System | RBAC | User roles: admin, moderator, support |
| Organization | RBAC + ABAC | Org-specific roles with attributes |
| Collection | RBAC + ABAC | Collection-level roles with context |
| Record | RBAC | Record-level permissions |
| API | RBAC | API endpoint permissions |

## 7. Error Handling Strategy

### 7.1 Error Categories

| Category | Description | HTTP Status | Recovery |
|----------|-------------|-------------|----------|
| Client Error | Invalid input, validation failures | 400 | User correction |
| Authentication Error | Invalid/missing credentials | 401 | Re-authentication |
| Authorization Error | Insufficient permissions | 403 | Permission escalation |
| Not Found Error | Resource doesn't exist | 404 | User feedback |
| Conflict Error | Concurrent modification | 409 | Retry with latest state |
| Server Error | Internal system errors | 500 | System recovery |
| Service Unavailable | External service down | 503 | Circuit breaker |

### 7.2 Error Handling Implementation

```java
// Global exception handler
@RestControllerAdvice
public class GlobalExceptionHandler {
    
    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(ValidationException e) {
        return ResponseEntity.badRequest().body(ErrorResponse.of(e));
    }
    
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFoundException(ResourceNotFoundException e) {
        return ResponseEntity.notFound().build();
    }
    
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDeniedException(AccessDeniedException e) {
        return ResponseEntity.status(FORBIDDEN).body(ErrorResponse.of(e));
    }
    
    @ExceptionHandler(ConcurrencyException.class)
    public ResponseEntity<ErrorResponse> handleConcurrencyException(ConcurrencyException e) {
        return ResponseEntity.status(CONFLICT).body(ErrorResponse.of(e));
    }
    
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception e) {
        log.error("Unexpected error", e);
        return ResponseEntity.internalServerError().body(ErrorResponse.of(e));
    }
}
```

### 7.3 Circuit Breaker Pattern

```java
@Service
@CircuitBreaker(name = "elasticsearch", fallbackMethod = "searchFallback")
public class SearchService {
    
    public SearchResults search(String query, SearchFilters filters) {
        return elasticsearchClient.search(query, filters);
    }
    
    public SearchResults searchFallback(String query, SearchFilters filters, Throwable throwable) {
        log.warn("Elasticsearch circuit breaker triggered", throwable);
        return searchFromDatabase(query, filters);
    }
}
```

## 8. Transaction Management

### 8.1 Transaction Boundaries

| Operation | Transaction Scope | Isolation Level |
|-----------|-------------------|-----------------|
| User registration | User + Authentication | READ_COMMITTED |
| Organization creation | Organization + Owner | SERIALIZABLE |
| Collection creation | Collection + Permissions | READ_COMMITTED |
| Record creation | Record + Metadata + Media | READ_COMMITTED |
| Media upload | Media + ProcessingJob | READ_COMMITTED |
| Permission update | Permission + Audit | READ_COMMITTED |

### 8.2 Transaction Management Strategy

```java
@Service
@Transactional(readOnly = true)
public class UserService {
    
    @Transactional
    public User createUser(CreateUserCommand command) {
        // User creation logic
    }
    
    @Transactional(readOnly = true)
    public User getUser(UUID userId) {
        // User retrieval logic
    }
}
```

### 8.3 Distributed Transactions

For operations spanning multiple modules:

| Scenario | Strategy | Implementation |
|----------|----------|----------------|
| Collection creation | Chained transactions | Single transaction, fail-fast |
| Record creation | Eventual consistency | Domain event + compensation |
| Permission update | SAGA pattern | Compensation transactions |
| Bulk operations | Batch with retries | Retry logic + dead letter queue |

## 9. Event-Driven Architecture

### 9.1 Event Flow

```
┌─────────────────────────────────────────────────────────────────────┐
│                        Event-Driven Flow                           │
├─────────────────────────────────────────────────────────────────────┤
│  ┌──────────────┐        ┌──────────────┐        ┌──────────────┐  │
│  │   Domain     │        │    Kafka     │        │   Consumer   │  │
│  │   Service    │ ──────>│   Cluster    │ ──────>│   Service    │  │
│  └──────────────┘        └──────────────┘        └──────────────┘  │
│           │                        │                        │      │
│           ▼                        ▼                        ▼      │
│  ┌──────────────┐        ┌──────────────┐        ┌──────────────┐  │
│  │   Audit      │        │   Search     │        │   Notification│ │
│  │   Service    │        │   Service    │        │   Service    │  │
│  └──────────────┘        └──────────────┘        └──────────────┘  │
│           │                        │                        │      │
│           ▼                        ▼                        ▼      │
│  ┌──────────────┐        ┌──────────────┐        ┌──────────────┐  │
│  │   Email      │        │   Analytics  │        │   Processing │  │
│  │   Service    │        │   Service    │        │   Service    │  │
│  └──────────────┘        └──────────────┘        └──────────────┘  │
└─────────────────────────────────────────────────────────────────────┘
```

### 9.2 Event Types

| Event Category | Event Type | Description |
|----------------|------------|-------------|
| User | UserCreated | New user registration |
| User | UserUpdated | User profile changes |
| User | UserDeleted | User account deletion |
| Organization | OrganizationCreated | New organization setup |
| Organization | OrganizationUpdated | Organization changes |
| Organization | MemberAdded | New organization member |
| Collection | CollectionCreated | New collection created |
| Collection | CollectionUpdated | Collection changes |
| Record | RecordCreated | New archive record |
| Record | RecordUpdated | Record metadata changes |
| Record | RecordStatusChanged | Record workflow state change |
| Media | MediaUploaded | New media file uploaded |
| Media | MediaProcessed | Media processing complete |
| Access | PermissionChanged | Access control changes |
| Access | AccessRequestCreated | New access request |
| Audit | AuditLogCreated | Audit log entry |

## 10. Deployment Architecture

### 10.1 AWS Infrastructure

```
┌─────────────────────────────────────────────────────────────────────┐
│                        AWS Infrastructure                            │
├─────────────────────────────────────────────────────────────────────┤
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │                     VPC Architecture                         │  │
│  │  ┌─────────────────┐  ┌─────────────────┐  ┌──────────────┐   │  │
│  │  │  Public Subnet  │  │ Private Subnet  │  │  Data Subnet │   │  │
│  │  │  - ALB          │  │  - App Servers  │  │  - RDS       │   │  │
│  │  │  - NAT Gateway  │  │  - API Gateway  │  │  - Redis     │   │  │
│  │  └─────────────────┘  └─────────────────┘  └──────────────┘   │  │
│  │  ┌─────────────────┐  ┌─────────────────┐                     │  │
│  │  │  Internet Gateway│  │  VPN Gateway    │                     │  │
│  │  └─────────────────┘  └─────────────────┘                     │  │
│  └──────────────────────────────────────────────────────────────┘  │
│  ┌──────────────────────────────────────────────────────────────┐  │
│  │                    Services                                  │  │
│  │  ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐  │  │
│  │  │  ALB    │ │  RDS    │ │  Redis  │ │  S3     │ │  CloudWatch││  │
│  │  └─────────┘ └─────────┘ └─────────┘ └─────────┘ └─────────┘  │  │
│  └──────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────┘
```

### 10.2 Deployment Pipeline

```
┌─────────────────────────────────────────────────────────────────────┐
│                        CI/CD Pipeline                              │
├─────────────────────────────────────────────────────────────────────┤
│  ┌─────────┐    ┌─────────┐    ┌─────────┐    ┌─────────┐    ┌──────┐│
│  │  Source │ ─> │  Build  │ ─> │  Test   │ ─> │  Stage  │ ─> │Prod  ││
│  └─────────┘    └─────────┘    └─────────┘    └─────────┘    └──────┘│
│       │              │              │              │             │     │
│       ▼              ▼              ▼              ▼             ▼     │
│  GitHub    Jenkins/AWS CodeBuild    │    Staging Environment  Production│
│                                    │              │             │       │
│                                    ▼              ▼             ▼       │
│                              Security Scan   QA Tests       Load Tests│
└─────────────────────────────────────────────────────────────────────┘
```

## 11. Monitoring and Observability

### 11.1 Logging Strategy

| Level | Format | Destination | Retention |
|-------|--------|-------------|-----------|
| Access | JSON | Elasticsearch | 30 days |
| Application | JSON | Elasticsearch | 90 days |
| Error | JSON + Stacktrace | Elasticsearch + Sentry | 1 year |
| Audit | JSON | PostgreSQL + S3 | 7 years |

### 11.2 Metrics Strategy

| Metric Type | Tools | Alert Threshold |
|-------------|-------|-----------------|
| System | Prometheus + Grafana | CPU > 80%, Memory > 85% |
| Application | Micrometer | Error rate > 1%, Latency > 1s |
| Business | Custom Dashboard | Success rate < 99% |
| User | Google Analytics | Bounce rate > 70% |

### 11.3 Health Checks

| Endpoint | Purpose | Critical |
|----------|---------|----------|
| `/health/live` | Liveness probe | No |
| `/health/ready` | Readiness probe | Yes |
| `/health/db` | Database connectivity | Yes |
| `/health/redis` | Cache connectivity | No |
| `/health/es` | Elasticsearch connectivity | Yes |

## 12. Scalability Strategy

### 12.1 Horizontal Scaling

| Component | Scaling Method | Auto-scaling |
|-----------|---------------|--------------|
| Application Servers | EC2 Auto Scaling | Yes (CPU/Memory) |
| Database | Read Replicas | Manual |
| Cache | Redis Cluster | Yes (node count) |
| Search | ES Cluster | Yes (data nodes) |
| Media Storage | S3 | Automatic |

### 12.2 Database Scaling Strategy

| Strategy | Description | Implementation |
|----------|-------------|----------------|
| Read Replicas | Separate read/write connections | DataSource routing |
| Connection Pooling | HikariCP optimization | Configured pool size |
| Query Optimization | Indexes, query tuning | APM monitoring |
| Caching | Redis caching | Cache-aside pattern |
| Partitioning | Future sharding | Database design |

## 13. Disaster Recovery

### 13.1 Backup Strategy

| Data Type | Frequency | Retention | Location |
|-----------|-----------|-----------|----------|
| Database | Every 6 hours | 30 days | S3 |
| Database | Every 24 hours | 1 year | S3 Glacier |
| Configuration | On change | Indefinite | S3 |
| Media | Real-time replication | 7 days | S3 cross-region |

### 13.2 Recovery Objectives

| Metric | Target | Description |
|--------|--------|-------------|
| RPO | 6 hours | Maximum data loss acceptable |
| RTO | 4 hours | Time to restore services |
| MTD | 99.9% | Monthly time available for disaster |

## 14. Security Compliance

### 14.1 Compliance Frameworks

| Framework | Status | Implementation |
|-----------|--------|----------------|
| GDPR | Implemented | Data subject rights, consent management |
| CCPA | Implemented | Data deletion, opt-out |
| SOC2 | In Progress | Security controls, auditing |
| ISO 27001 | Planned | Information security management |

### 14.2 Data Protection

| Data Type | Encryption | Access Control | Audit |
|-----------|------------|----------------|-------|
| Personal Data | AES-256 | RBAC | Yes |
| Organization Data | AES-256 | RBAC | Yes |
| Media Files | AES-256 | RBAC | Yes |
| Audit Logs | AES-256 | Admin Only | Yes |

---

**Version**: 1.0  
**Last Updated**: December 28, 2026  
**Next Review**: January 5, 2027
