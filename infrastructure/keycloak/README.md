# Keycloak Configuration

## Overview

This directory contains Keycloak configuration for EchoArchive local development environment.

## Quick Start

### Start Keycloak with Docker Compose

```bash
docker-compose -f infrastructure/compose/docker-compose.yml up -d keycloak
```

Keycloak will be available at: http://localhost:8081

Default credentials:
- **Username:** admin
- **Password:** admin

### Import Realm

The `echoarchive-realm.json` file is automatically imported when Keycloak starts.

You can also manually import it:

```bash
# Using curl
curl -X POST http://localhost:8081/admin/realms \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <admin-token>" \
  -d @infrastructure/keycloak/realm-export/echoarchive-realm.json
```

## Realm Configuration

### Realm Name

`echoarchive`

### Clients

| Client ID | Type | Purpose |
|-----------|------|---------|
| echoarchive-web | Public | React web application |
| echoarchive-mobile | Public | React Native mobile application |
| echoarchive-api | Confidential | Backend API |

### Users

Create users in Keycloak admin console at: http://localhost:8081/admin/echoarchive/console/

Default users (for testing):
- `admin@example.com` (password: admin)
- `researcher@example.com` (password: researcher)
- `contributor@example.com` (password: contributor)

## Development Setup

### Keycloak Configuration

1. Access Keycloak admin console
2. Navigate to **Realm Settings**
3. Configure:
   - Email settings (SMTP)
   - Password policy
   - Brute-force protection
   - MFA settings

### OIDC Clients

Configure each client:

1. Navigate to **Clients** → **Create client**
2. Select client type (Public or Confidential)
3. Configure OIDC settings
4. Set redirect URIs
5. Configure audience mapper

## Testing

### Test Login Flow

1. Visit web app: http://localhost:5173
2. Click "Sign in with Keycloak"
3. You should be redirected to Keycloak login
4. After login, you should be redirected back
5. Token should be validated by backend

### Test API Access

```bash
# Get token (using password grant for testing)
curl -X POST http://localhost:8081/realms/echoarchive/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=echoarchive-web" \
  -d "grant_type=password" \
  -d "username=admin@example.com" \
  -d "password=admin" \
  -d "scope=openid"

# Use token to access API
curl http://localhost:8080/api/v1/users/me \
  -H "Authorization: Bearer <access_token>"
```

## Production Considerations

### Security

- **Never use default passwords** in production
- **Enable HTTPS** with valid certificate
- **Configure strong password policies**
- **Enable MFA** for privileged accounts
- **Regularly rotate client secrets**

### High Availability

- Use Keycloak clustering
- Configure database connection pooling
- Enable caching
- Use load balancer

### Backup and Recovery

- Regular backups of Keycloak data
- Database backups
- Realm export backups
- Test recovery procedures

## Troubleshooting

### Keycloak won't start

- Check port 8081 is not in use
- Verify Docker volume permissions
- Check Keycloak logs: `docker-compose -f infrastructure/compose/docker-compose.yml logs keycloak`

### Can't login

- Verify user exists in Keycloak
- Check password policy
- Review Keycloak logs for errors
- Ensure email verification is complete (if enabled)

### Token validation failing

- Verify issuer URI matches: `http://localhost:8081/realms/echoarchive`
- Check audience is set to: `echoarchive-api`
- Verify token not expired
- Check Keycloak is running and accessible

## Scripts

### Start Keycloak

```bash
# Using docker-compose
docker-compose -f infrastructure/compose/docker-compose.yml up -d keycloak

# Using keycloak command
./scripts/dev/start-keycloak.sh
```

### Stop Keycloak

```bash
docker-compose -f infrastructure/compose/docker-compose.yml down keycloak
```

### Export Realm

```bash
docker exec -it echoarchive-keycloak /opt/keycloak/bin/kc.sh export \
  --dir /opt/keycloak/data/export \
  --realm echoarchive
```