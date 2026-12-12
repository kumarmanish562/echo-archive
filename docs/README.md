# EchoArchive Documentation

## Project Status

- **Repository Status**: Active Local Development
- **Platform Architecture**: Modular Monolith (`echoarchive-api` + React Web + React Native Mobile)

## Documentation Structure

## Feature Documentation

- [Semantic Search, Knowledge Indexing & Discovery](semantic-search/README.md)
- [AI-Powered Cultural Discovery & RAG](ai-discovery/README.md)
- [Community Collaboration & Knowledge Contribution](community-collaboration/README.md)
- [Cultural Timeline & Geospatial Discovery](cultural-timeline-geospatial/README.md)
- [Analytics, Insights & Impact Measurement](analytics-insights/README.md)
- [Advanced AI Intelligence & Personalized Cultural Discovery](advanced-ai-discovery/README.md)
- [Institutional Collaboration, Interoperability & External Integrations](institutional-interoperability/README.md)
- [Production Security, Performance, Reliability & Governance](production-hardening/README.md)
- [STRIDE Security Threat Model](production-hardening/threat-model.md)

### Development Environment

This section documents the complete local development environment for EchoArchive.

**Documents**:
- [README](development-environment/README.md) - Development environment overview
- [Prerequisites](development-environment/prerequisites.md) - Tool installation guide

## Repository Structure

```
echoarchive/
├── apps/
│   ├── backend/echoarchive-api/    # Spring Boot REST API
│   ├── web/echoarchive-web/        # React web application
│   └── mobile/echoarchive-mobile/  # React Native mobile app
├── infrastructure/
│   ├── compose/                    # Docker Compose files
│   ├── database/init/              # Database migrations
│   └── keycloak/                   # Keycloak configuration
├── contracts/
│   ├── openapi/                    # OpenAPI specifications
│   ├── events/                     # Event contracts
│   └── schemas/                    # Data schemas
├── scripts/                        # Development scripts
├── .github/workflows/              # CI/CD pipelines
├── docs/                           # Project documentation
├── .editorconfig                   # Code formatting
├── .env.example                    # Environment template
├── .gitignore                      # Git ignore rules
├── package.json                    # pnpm workspace config
├── pnpm-workspace.yaml             # Monorepo config
├── README.md                       # Project overview
└── CONTRIBUTING.md                 # Contribution guidelines
```

## Technology Stack

### Backend
- Java 21, Spring Boot 3.2
- PostgreSQL 15 + PostGIS + pgvector
- Redis 7.2
- Kafka 3.6
- Keycloak 21.1
- MinIO for object storage

### Frontend
- React 18, TypeScript, Vite
- Tailwind CSS
- React Router, TanStack Query, Zustand

### Mobile
- React Native 0.73, Expo 50
- TypeScript, Expo Router

### Infrastructure
- Docker Compose
- GitHub Actions CI/CD

## Quick Start

```bash
# Clone and setup
git clone https://github.com/kumarmanish562/echoarchive.git
cd echoarchive
cp .env.example .env

# Start infrastructure
docker compose -f infrastructure/compose/docker-compose.yml up -d

# Start backend
cd apps/backend/echoarchive-api
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# Start web
cd apps/web/echoarchive-web
pnpm install
pnpm dev

# Start mobile
cd apps/mobile/echoarchive-mobile
pnpm install
pnpm start
```

## Contributing

See [CONTRIBUTING.md](../CONTRIBUTING.md) for details.

## License

This project is proprietary and confidential.