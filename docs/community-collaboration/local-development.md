# Local Development Setup

```powershell
# 1. Start local infrastructure (Postgres+pgvector, Redis, Kafka, MinIO, Keycloak)
docker compose -f infrastructure/compose/docker-compose.yml up -d

# 2. Run Search, AI Discovery, and Community backend tests
cd apps/backend/echoarchive-api
mvn test "-Dtest=com.echoarchive.community.*Test,com.echoarchive.ai.*Test,com.echoarchive.search.*Test"

# 3. Start backend API
mvn spring-boot:run "-Dspring-boot.run.profiles=local"

# 4. Web & Mobile
cd apps/web/echoarchive-web && npm run dev
cd apps/mobile/echoarchive-mobile && npx expo start
```
