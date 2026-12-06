# Prerequisites

Before starting development on EchoArchive, ensure you have the following tools installed.

## Required Tools

### 1. Docker Desktop

**Purpose**: Run local infrastructure (PostgreSQL, Redis, Kafka, Keycloak, MinIO)

**Installation**:
- [Download Docker Desktop](https://www.docker.com/products/docker-desktop/)
- Install and start Docker Desktop
- Verify installation: `docker --version`

### 2. Java 21 LTS

**Purpose**: Run Spring Boot backend

**Installation**:
- [Download Eclipse Temurin 21](https://adoptium.net/temurin/releases/?version=21)
- Install and verify:
```bash
java -version
# Should show: openjdk version "21.x.x"
javac -version
```

### 3. Node.js LTS

**Purpose**: Web and mobile application development

**Installation**:
- [Download Node.js LTS](https://nodejs.org/)
- Verify installation:
```bash
node --version
npm --version
```

### 4. pnpm

**Purpose**: Monorepo package management

**Installation**:
```bash
npm install -g pnpm
# or use corepack
corepack enable pnpm
pnpm --version
```

### 5. Android Studio (Optional for Mobile Development)

**Purpose**: React Native mobile development and Android emulator

**Installation**:
- [Download Android Studio](https://developer.android.com/studio)
- Install Android SDK and create an AVD

## Git Configuration

### GitHub Account

1. Create a [GitHub account](https://github.com/)
2. Configure Git:
```bash
git config --global user.name "Your Name"
git config --global user.email "your.email@example.com"
```

### Clone Repository

```bash
git clone https://github.com/kumarmanish562/echoarchive.git
cd echoarchive
```

## Verification Script

Run these commands to verify all prerequisites:

```bash
# Verify Java
java -version
javac -version

# Verify Node and npm
node --version
npm --version

# Verify pnpm
pnpm --version

# Verify Docker
docker --version
docker compose version

# Verify Git
git --version
```

## Troubleshooting

### Java Version Issues

If Java version is not 21:
```bash
# Check installed versions
/usr/libexec/java_home -V

# Set JAVA_HOME
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH=$JAVA_HOME/bin:$PATH
```

### Docker Desktop Issues

If Docker Desktop is not running:
- Start Docker Desktop application
- Wait for Docker to show "Docker is running"
- Verify with `docker info`

### pnpm Installation Issues

```bash
# Reinstall pnpm
npm uninstall -g pnpm
npm install -g pnpm

# Or use corepack
corepack enable
```