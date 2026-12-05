# Local Development Environment

No AWS or external cloud infrastructure is required.

1. Start Docker infrastructure (PostgreSQL with pgvector + PostGIS, Redis, Kafka, MinIO, Keycloak, plus optional `--profile ai` Ollama):
   ```powershell
   docker compose -f infrastructure/compose/docker-compose.yml --profile ai up -d
   docker exec -it echoarchive-ollama ollama pull nomic-embed-text
   docker exec -it echoarchive-ollama ollama pull qwen2.5:7b-instruct
   ```
2. Run backend (`ECHO_AI_PROVIDER=ollama` default, or `mock-local` without Ollama):
   ```powershell
   cd apps/backend/echoarchive-api
   mvn spring-boot:run "-Dspring-boot.run.profiles=local"
   ```
3. Run Web (`http://localhost:5173`):
   ```powershell
   cd apps/web/echoarchive-web
   npm run dev
   ```
4. Run Mobile (Expo):
   ```powershell
   cd apps/mobile/echoarchive-mobile
   npx expo start
   ```
