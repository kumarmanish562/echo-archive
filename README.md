# EchoArchive

AI-powered digital cultural heritage preservation and discovery platform built with Java, Spring Boot, React, React Native, Kafka, and PostgreSQL.

## Technology Stack

| Layer | Technology |
|-------|------------|
| Backend | Java 21, Spring Boot 3.2, PostgreSQL, Redis, Kafka |
| Web | React 18, TypeScript, Vite, Tailwind CSS |
| Mobile | React Native, Expo, TypeScript |
| Infrastructure | Docker Compose, Keycloak, MinIO |
| CI/CD | GitHub Actions |

## Repository Structure

```
echoarchive/
├── apps/
│   ├── backend/echoarchive-api/    # Spring Boot REST API
│   ├── web/echoarchive-web/        # React web application
│   └── mobile/echoarchive-mobile/  # React Native mobile app
├── infrastructure/
│   ├── compose/                    # Docker Compose files
│   └── keycloak/                   # Keycloak configuration
├── contracts/
│   ├── openapi/                    # OpenAPI specifications
│   └── events/                     # Event contracts
├── docs/
│   ├── phase-00-product-discovery/
│   ├── phase-01-architecture/
│   └── phase-02-development-environment/
├── scripts/                        # Development scripts
├── .github/workflows/              # CI/CD pipelines
└── .env.example                    # Environment variables template
```

## Prerequisites

- **Java 21 LTS** - Backend runtime
- **Node.js LTS** - Web and mobile development
- **pnpm** - Monorepo package management
- **Docker Desktop** - Local infrastructure
- **Android Studio** - Mobile development (for Android builds)

## Quick Start

### 1. Clone the Repository

```bash
git clone https://github.com/kumarmanish562/echoarchive.git
cd echoarchive
```

### 2. Setup Environment

```bash
# Copy environment template
cp .env.example .env

# Start infrastructure (PostgreSQL, Redis, Kafka, etc.)
docker compose -f infrastructure/compose/docker-compose.yml up -d
```

### 3. Start Backend

```bash
cd apps/backend/echoarchive-api
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

### 4. Start Web Application

```bash
cd apps/web/echoarchive-web
pnpm install
pnpm dev
```

### 5. Start Mobile Application

```bash
cd apps/mobile/echoarchive-mobile
pnpm install
pnpm start
```

## Development Commands

### Infrastructure
```bash
# Start all services
docker compose -f infrastructure/compose/docker-compose.yml up -d

# Stop services
docker compose -f infrastructure/compose/docker-compose.yml down

# View logs
docker compose -f infrastructure/compose/docker-compose.yml logs -f

# Reset (removes data)
docker compose -f infrastructure/compose/docker-compose.yml down -v
```

### Backend
```bash
# Build
./mvnw clean package

# Run tests
./mvnw test

# Run with profile
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

### Web
```bash
# Install dependencies
pnpm install

# Development server
pnpm dev

# Build for production
pnpm build

# Lint
pnpm lint
```

### Mobile
```bash
# Install dependencies
pnpm install

# Start development server
pnpm start

# Android build
pnpm android

# iOS build
pnpm ios
```

## Local Service Access

| Service | URL |
|---------|-----|
| React Web | http://localhost:5173 |
| Spring Boot API | http://localhost:8080 |
| Health Check | http://localhost:8080/actuator/health |
| Keycloak Admin | http://localhost:8081 |
| MinIO Console | http://localhost:9001 |
| PostgreSQL | localhost:5432 |
| Redis | localhost:6379 |

## CI/CD

The project uses GitHub Actions for continuous integration:

- **Backend CI**: Build, test, and package the Spring Boot application
- **Frontend CI**: Lint, type-check, and build the React application
- **Mobile CI**: Lint, type-check, and validate Expo configuration
- **Security Scan**: Vulnerability scanning and dependency checks

## Documentation

- [Product Requirements & Discovery](docs/phase-00-product-discovery/)
- [System Architecture](docs/phase-01-architecture/)
- [Development Environment](docs/phase-02-development-environment/)

## Contributing

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'feat: add some amazing feature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## License

This project is proprietary and confidential.

## Contact

Project Maintainer: Kumar Manish