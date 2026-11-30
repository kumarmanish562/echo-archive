# Phase 02 — Development Environment

**Duration**: 1 week  
**Status**: ✅ Complete  
**Date**: December 28, 2026

## Overview

Phase 02 establishes a complete, reproducible local development environment for the EchoArchive platform. This phase creates the foundation for all subsequent development work.

## What Was Implemented

### 1. Git Monorepo Structure
- ✅ Monorepo layout with `apps/` and `infrastructure/` directories
- ✅ pnpm workspace configuration
- ✅ Maven Wrapper for reproducible builds
- ✅ Branch strategy with `main`, `develop`, and feature branches
- ✅ .gitignore and .editorconfig

### 2. Backend (Spring Boot)
- ✅ Java 21 Spring Boot application with Maven
- ✅ Health endpoints at `/actuator/health` and `/api/v1/system/status`
- ✅ Configuration separation (application.yml, application-local.yml)
- ✅ PostgreSQL, Redis, Kafka, Keycloak, MinIO integration
- ✅ Maven Wrapper for reproducible builds

### 3. Web Application (React + Vite)
- ✅ React 18 with TypeScript and Vite
- ✅ React Router, TanStack Query, Zustand
- ✅ Tailwind CSS configuration
- ✅ ESLint and Prettier setup
- ✅ API client with Axios

### 4. Mobile Application (React Native + Expo)
- ✅ Expo project with TypeScript
- ✅ Expo Router navigation
- ✅ TanStack Query and Zustand
- ✅ Expo SecureStore integration
- ✅ Android and iOS configuration

### 5. Local Infrastructure (Docker Compose)
- ✅ PostgreSQL with PostGIS and pgvector
- ✅ Redis cache
- ✅ Elasticsearch for search
- ✅ Kafka event broker
- ✅ Keycloak identity provider
- ✅ MinIO object storage
- ✅ Mailpit for email testing
- ✅ Health checks and persistent volumes

### 6. CI/CD Pipeline
- ✅ GitHub Actions workflows
- ✅ Backend CI (Maven build and tests)
- ✅ Frontend CI (lint, type-check, build)
- ✅ Mobile CI (lint, type-check)
- ✅ Security scanning
- ✅ Integration tests

## Technology Stack

| Component | Version | Purpose |
|-----------|---------|---------|
| Java | 21 LTS | Backend runtime |
| Spring Boot | 3.2.1 | REST API framework |
| PostgreSQL | 15 + PostGIS + pgvector | Database |
| Redis | 7.2 | Cache |
| Kafka | 3.6 | Event streaming |
| Keycloak | 21.1.1 | Identity |
| MinIO | 2024-01-08 | Object storage |
| React | 18.2 | Web framework |
| React Native | 0.73 | Mobile framework |
| Expo | 50 | Mobile development |

## Getting Started

### Prerequisites

1. **Docker Desktop** installed and running
2. **Java 21 LTS** installed
3. **Node.js LTS** installed
4. **pnpm** installed (`npm install -g pnpm`)
5. **Android Studio** installed (for mobile development)

### Setup Steps

```bash
# 1. Clone the repository
git clone https://github.com/kumarmanish562/echoarchive.git
cd echoarchive

# 2. Copy environment template
cp .env.example .env

# 3. Start infrastructure
docker compose -f infrastructure/compose/docker-compose.yml up -d

# 4. Start backend
cd apps/backend/echoarchive-api
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# 5. Start web application
cd apps/web/echoarchive-web
pnpm install
pnpm dev

# 6. Start mobile application
cd apps/mobile/echoarchive-mobile
pnpm install
pnpm start
```

## Verification Checklist

- [ ] Backend starts successfully
- [ ] Health endpoint returns UP status
- [ ] Web application opens in browser
- [ ] Mobile application launches in emulator
- [ ] PostgreSQL is accessible with required extensions
- [ ] Redis connectivity test passes
- [ ] Kafka broker is reachable
- [ ] Keycloak admin console loads
- [ ] MinIO console is accessible

## Next Steps

After Phase 02 is complete and approved, the next phase will focus on:

- **Phase 03**: Identity & Access Management
  - Keycloak integration
  - Login/registration flows
  - User profiles and organizations
  - Authorization and permissions

## Documentation

- [Prerequisites](prerequisites.md)
- [Repository Structure](repository-structure.md)
- [Git Workflow](git-workflow.md)
- [Backend Setup](backend-setup.md)
- [Web Setup](web-setup.md)
- [Mobile Setup](mobile-setup.md)
- [Docker Compose Guide](docker-compose-guide.md)
- [Environment Configuration](environment-configuration.md)
- [GitHub Actions](github-actions.md)
- [Testing Guide](testing-guide.md)
- [Troubleshooting](troubleshooting.md)