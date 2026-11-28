# API Gateway Architecture

## 1. Overview

This document defines the API Gateway architecture for EchoArchive, providing centralized request routing, authentication, rate limiting, and monitoring.

## 2. Technology Stack

| Component | Technology | Version |
|-----------|------------|---------|
| Gateway | Kong | 3.6 |
| Load Balancer | AWS ALB | - |
| DNS | AWS Route 53 | - |
| Certificate | AWS ACM | - |
| Monitoring | Prometheus + Grafana | - |

## 3. Gateway Architecture

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                            API Gateway Layer                                    │
├─────────────────────────────────────────────────────────────────────────────────┤
│  ┌─────────────────────────────────────────────────────────────────────────┐   │
│  │                    AWS Application Load Balancer                         │   │
│  │  - TLS Termination                                                       │   │
│  │  - Health Checks                                                         │   │
│  │  - SSL Certificate Management                                            │   │
│  └─────────────────────────────────────────────────────────────────────────┘   │
│                                    │                                             │
│                                    ▼                                             │
│  ┌─────────────────────────────────────────────────────────────────────────┐   │
│  │                         Kong API Gateway                                  │   │
│  │  ┌───────────────────────────────────────────────────────────────────┐  │   │
│  │  │                    Kong Ingress Controller                          │  │   │
│  │  │  - Kubernetes Ingress Resource                                      │  │   │
│  │  │  - Custom KongResources                                             │  │   │
│  │  └───────────────────────────────────────────────────────────────────┘  │   │
│  │  ┌───────────────────────────────────────────────────────────────────┐  │   │
│  │  │                    Kong Plugins                                     │  │   │
│  │  │  - JWT Authentication                                               │  │   │
│  │  │  - ACL (Access Control List)                                        │  │   │
│  │  │  - Rate Limiting                                                    │  │   │
│  │  │  - IP Restriction                                                   │  │   │
│  │  │  - Request/Response Transformation                                  │  │   │
│  │  │  - Logging                                                          │  │   │
│  │  │  - Metrics                                                          │  │   │
│  │  │  - Circuit Breaker                                                  │  │   │
│  │  └───────────────────────────────────────────────────────────────────┘  │   │
│  └─────────────────────────────────────────────────────────────────────────┘   │
│                                    │                                             │
│                                    ▼                                             │
│  ┌─────────────────────────────────────────────────────────────────────────┐   │
│  │                    Backend Services                                       │   │
│  │  - User Service                                                          │   │
│  │  - Organization Service                                                  │   │
│  │  - Collection Service                                                    │   │
│  │  - Record Service                                                        │   │
│  │  - Media Service                                                         │   │
│  │  - Search Service                                                        │   │
│  │  - Access Service                                                        │   │
│  └─────────────────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────────────────┘
```

## 4. Kong Configuration

### 4.1 Services and Routes

| Service | Routes | Upstream |
|---------|--------|----------|
| User Service | `/api/v1/users/*` | `user-service:8080` |
| Auth Service | `/api/v1/auth/*` | `auth-service:8080` |
| Organization Service | `/api/v1/organizations/*` | `organization-service:8080` |
| Collection Service | `/api/v1/collections/*` | `collection-service:8080` |
| Record Service | `/api/v1/records/*` | `record-service:8080` |
| Media Service | `/api/v1/media/*` | `media-service:8080` |
| Search Service | `/api/v1/search/*` | `search-service:8080` |
| Access Service | `/api/v1/access/*` | `access-service:8080` |
| Audit Service | `/api/v1/audit/*` | `audit-service:8080` |
| Notification Service | `/api/v1/notifications/*` | `notification-service:8080` |

### 4.2 Kong Plugins

#### JWT Authentication Plugin

```yaml
# JWT Plugin Configuration
- name: jwt
  config:
    key_claim_name: kid
    claims_to_verify: ["exp", "iat"]
    key_claim_name: kid
    secret_is_base64: false
```

#### Rate Limiting Plugin

```yaml
# Rate Limiting Plugin Configuration
- name: rate-limiting
  config:
    minute: 60
    hour: 1000
    policy: local
    limit_by: consumer
    error_code: 429
    error_message: "Rate limit exceeded. Please try again later."
```

#### ACL Plugin

```yaml
# ACL Plugin Configuration
- name: acl
  config:
    hide_groups_header: true
    allow:
      - sys-admin
      - org-admin
      - curator
      - researcher
      - viewer
```

#### Request Transformation Plugin

```yaml
# Request Transformation Plugin
- name: request-transformer
  config:
    add:
      headers:
        - X-Request-ID:${uuid}
        - X-Forwarded-Proto: https
        - X-Forwarded-For: $remote_addr
```

## 5. Security Configuration

### 5.1 HTTPS Configuration

```
# TLS Configuration
- protocols: TLSv1.2, TLSv1.3
- ciphers: ECDHE-ECDSA-AES256-GCM-SHA384:ECDHE-RSA-AES256-GCM-SHA384
- certificate: wildcards.echoarchive.com (wildcard certificate)
```

### 5.2 IP Restriction

| Environment | Allowed IPs |
|-------------|-------------|
| Production | 10.0.0.0/8, 172.16.0.0/12, 192.168.0.0/16 |
| Development | 0.0.0.0/0 |
| Staging | 10.0.0.0/8, 172.16.0.0/12 |

### 5.3 CORS Configuration

```json
{
  "origins": ["https://echoarchive.com", "https://app.echoarchive.com"],
  "methods": ["GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"],
  "headers": ["Content-Type", "Authorization", "X-API-Key"],
  "expose_headers": ["X-RateLimit-Limit", "X-RateLimit-Remaining"],
  "max_age": 86400
}
```

## 6. API Versioning Strategy

### 6.1 URL Versioning

```
/api/v1/...    # Current stable version
/api/v2/...    # Next major version (when ready)
```

### 6.2 Version Deprecation

| Version | Status | Deprecation Date | EOL Date |
|---------|--------|------------------|----------|
| v1 | Current | N/A | N/A |
| v2 | Planned | Q3 2025 | Q4 2026 |

## 7. Monitoring & Observability

### 7.1 Metrics

| Metric | Source | Dashboard |
|--------|--------|-----------|
| Request Count | Kong | API Gateway Dashboard |
| Error Rate | Kong + Backend | Error Tracking |
| Latency | Kong | Performance Dashboard |
| Throughput | Kong | Traffic Analysis |
| Rate Limiting | Kong | Rate Limiting Monitor |

### 7.2 Logging

| Log Type | Destination | Retention |
|----------|-------------|-----------|
| Access Logs | Elasticsearch | 30 days |
| Error Logs | Elasticsearch | 90 days |
| Kong Logs | Kafka + S3 | 7 days + 1 year |

### 7.3 Alerting

| Alert | Threshold | Channel |
|-------|-----------|---------|
| High Error Rate | > 1% | PagerDuty |
| High Latency | > 2s p95 | Slack |
| Rate Limiting | > 1000 req/min | Slack |
| Gateway Down | Service unavailable | PagerDuty |

## 8. Gateway Deployment

### 8.1 Kubernetes Deployment

```yaml
# Gateway Deployment
apiVersion: apps/v1
kind: Deployment
metadata:
  name: kong-gateway
spec:
  replicas: 3
  selector:
    matchLabels:
      app: kong
  template:
    metadata:
      labels:
        app: kong
    spec:
      containers:
      - name: kong
        image: kong:3.6
        ports:
        - containerPort: 8000
        - containerPort: 8443
        env:
        - name: KONG_DATABASE
          value: "off"
        - name: KONG_DECLARATIVE_CONFIG
          value: "/kong/declarative/kong.yml"
        - name: KONG_PROXY_ACCESS_LOG
          value: "/dev/stdout"
        volumeMounts:
        - name: config
          mountPath: /kong/declarative
      volumes:
      - name: config
        configMap:
          name: kong-config
```

### 8.2 Ingress Configuration

```yaml
# Kong Ingress Resources
apiVersion: networking.k8s.io/v1
kind: Ingress
metadata:
  name: echoarchive-gateway
  annotations:
    kubernetes.io/ingress.class: kong
    konghq.com/strip-path: "true"
spec:
  rules:
  - host: api.echoarchive.com
    http:
      paths:
      - path: /api/v1/users
        pathType: Prefix
        backend:
          service:
            name: user-service
            port:
              number: 8080
      - path: /api/v1/auth
        pathType: Prefix
        backend:
          service:
            name: auth-service
            port:
              number: 8080
```

## 9. Gateway Security Best Practices

### 9.1 Rate Limiting Tiers

| Tier | Requests/Minute | Requests/Day |
|------|-----------------|--------------|
| Anonymous | 10 | 100 |
| Free | 60 | 1,000 |
| Basic | 300 | 5,000 |
| Professional | 1,000 | 20,000 |
| Enterprise | 10,000 | 100,000 |

### 9.2 API Key Scopes

| Scope | Access Level |
|-------|--------------|
| read | Read-only operations |
| write | Read and write operations |
| admin | Full administrative access |
| media | Media upload and management |

## 10. Future Enhancements

### 10.1 Planned Features

| Feature | Description | Timeline |
|---------|-------------|----------|
| GraphQL Gateway | GraphQL-to-REST transformation | Q3 2025 |
| WebSocket Support | Real-time data streaming | Q4 2025 |
| Service Mesh Integration | Istio integration | Q1 2026 |
| AI Rate Limiting | Dynamic rate limiting based on AI analysis | Q2 2026 |

### 10.2 Architecture Evolution

```
Phase 1: Single Gateway (Current)
Phase 2: Multi-Region Gateway (Q2 2025)
Phase 3: Edge Gateway with CDN (Q3 2025)
Phase 4: Serverless Gateway (Q4 2026)
```

---

**Version**: 1.0  
**Last Updated**: December 28, 2026
