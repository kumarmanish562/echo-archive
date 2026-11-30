# Testing Strategy

## Overview

Comprehensive testing approach for Phase 03 Identity & Access Management.

## Test Categories

### 1. Unit Tests

| Test Type | Coverage | Tools |
|-----------|----------|-------|
| Service Tests | Business logic | JUnit 5, Mockito |
| Repository Tests | Data access | JUnit 5, Mockito |
| Controller Tests | API endpoints | Spring MVC Test |
| Security Tests | Authorization | Spring Security Test |

### 2. Integration Tests

| Test Type | Coverage | Tools |
|-----------|----------|-------|
| Database Tests | Schema and migrations | Testcontainers |
| API Tests | Full API flow | Testcontainers |
| Security Tests | JWT validation | Testcontainers |
| Organization Tests | Member workflows | Testcontainers |

### 3. End-to-End Tests

| Test Type | Coverage | Tools |
|-----------|----------|-------|
| Authentication Flow | Complete login flow | Cypress |
| Organization Workflow | Create, invite, manage | Cypress |
| Role-Based Access | Permission enforcement | Cypress |

## Unit Tests

### Identity Service Tests

```java
@Test
void getUserProfile_returnsUserProfile() {
    when(userProfileRepository.findById(userId)).thenReturn(Optional.of(userProfile));
    
    var response = identityService.getUserProfile(userId);
    
    assertNotNull(response);
    assertEquals(userId, response.id());
    assertEquals("Test User", response.displayName());
}
```

### Organization Service Tests

```java
@Test
void createOrganization_createsOwnerMembership() {
    when(userProfileRepository.findById(userId)).thenReturn(Optional.of(userProfile));
    when(roleRepository.findByCode("OWNER")).thenReturn(Optional.of(ownerRole));
    
    var response = organizationService.createOrganization(userId, request);
    
    verify(membershipRepository).save(argThat(membership -> 
        membership.getRoleId().equals(ownerRole.getId()) &&
        membership.getStatus().equals(ACTIVE)
    ));
}
```

### Security Service Tests

```java
@Test
void jwtValidation_rejectsExpiredToken() {
    var expiredToken = createExpiredToken();
    
    var result = jwtDecoder.validate(expiredToken);
    
    assertTrue(result.hasErrors());
}
```

## Integration Tests

### Database Integration Tests

```java
@Testcontainers
@SpringBootTest
class OrganizationRepositoryIntegrationTest {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");
    
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }
    
    @Test
    void organizationCreationPersistsToDatabase() {
        var organization = Organization.builder().name("Test Org").build();
        
        organizationRepository.save(organization);
        
        var saved = organizationRepository.findById(organization.getId());
        assertTrue(saved.isPresent());
    }
}
```

### API Integration Tests

```java
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class OrganizationApiIntegrationTest {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");
    
    @Test
    void createOrganization_requiresAuthentication() {
        mockMvc.perform(post("/api/v1/organizations")
                .contentType(APPLICATION_JSON)
                .content("{\"name\":\"Test Org\"}"))
            .andExpect(status().isUnauthorized());
    }
    
    @Test
    void createOrganization_returnsCreated() throws Exception {
        var token = createAuthToken();
        
        mockMvc.perform(post("/api/v1/organizations")
                .header("Authorization", "Bearer " + token)
                .contentType(APPLICATION_JSON)
                .content("{\"name\":\"Test Org\"}"))
            .andExpect(status().isCreated());
    }
}
```

### Security Integration Tests

```java
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");
    
    @Test
    void validToken_grantsAccess() {
        var token = createValidToken();
        
        mockMvc.perform(get("/api/v1/users/me")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());
    }
    
    @Test
    void expiredToken_deniesAccess() {
        var token = createExpiredToken();
        
        mockMvc.perform(get("/api/v1/users/me")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized());
    }
    
    @Test
    void invalidIssuer_deniesAccess() {
        var token = createTokenWithInvalidIssuer();
        
        mockMvc.perform(get("/api/v1/users/me")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized());
    }
}
```

## Security Tests

### Authentication Tests

| Test | Expected Result |
|------|-----------------|
| Valid Keycloak token | 200 OK |
| Missing token | 401 Unauthorized |
| Invalid signature | 401 Unauthorized |
| Expired token | 401 Unauthorized |
| Wrong issuer | 401 Unauthorized |
| Wrong audience | 401 Unauthorized |
| Disabled local user | 403 Forbidden |

### Organization Authorization Tests

| Test | Expected Result |
|------|-----------------|
| Create organization | Success for authorized user |
| Read accessible organization | Success |
| Read another organization's data | 403 Forbidden |
| Invite member as Owner | Success |
| Invite member as unauthorized Contributor | 403 Forbidden |
| Accept valid invitation | Success |
| Accept expired invitation | 403 Forbidden |
| Accept revoked invitation | 403 Forbidden |

### Collection Authorization Tests

| Test | Expected Result |
|------|-----------------|
| Contributor accesses private collection | 403 Forbidden |
| Researcher accesses permitted collection | 200 OK |
| User guesses another collection's UUID | 403 Forbidden |
| User from another organization | 403 Forbidden |
| Suspended member accesses collection | 403 Forbidden |

## Test Coverage Targets

| Component | Coverage Target |
|-----------|-----------------|
| Identity Service | 80% |
| Organization Service | 80% |
| Security Layer | 100% |
| API Controllers | 70% |
| Repositories | 90% |

## Test Data

### Test Users

| Email | Role | Status |
|-------|------|--------|
| owner@example.com | OWNER | ACTIVE |
| admin@example.com | ORG_ADMIN | ACTIVE |
| researcher@example.com | RESEARCHER | ACTIVE |
| contributor@example.com | CONTRIBUTOR | ACTIVE |
| suspended@example.com | CONTRIBUTOR | SUSPENDED |

### Test Organizations

| Name | Slug | Owner |
|------|------|-------|
| Test Organization 1 | test-org-1 | owner@example.com |
| Test Organization 2 | test-org-2 | admin@example.com |

## CI/CD Integration

### Pipeline Stages

```yaml
# .github/workflows/backend.yml
- name: Run Unit Tests
  run: mvn test -Dtest=**/*Test.java

- name: Run Integration Tests
  run: mvn test -Dtest=**/*IntegrationTest.java

- name: Security Tests
  run: mvn test -Dtest=**/*SecurityTest.java

- name: Code Coverage
  run: mvn jacoco:report
```

## Performance Tests

### Load Tests

| Endpoint | Expected QPS | Max Latency |
|----------|--------------|-------------|
| /api/v1/auth/me | 100 | 50ms |
| /api/v1/organizations | 50 | 100ms |
| /api/v1/organizations/{id} | 100 | 50ms |

### Stress Tests

| Test | Expected Behavior |
|------|-------------------|
| 1000 concurrent requests | Success rate > 99% |
| 10000 requests with 100 concurrent | No data corruption |
| Database connection pool exhaustion | Graceful degradation |

## Best Practices

### Test Naming

```java
// Good
void createOrganization_createsOwnerMembership()
void getUserProfile_returnsUserProfile_whenUserExists()
void inviteMember_throwsException_whenUserNotMember()

// Bad
void testCreateOrganization()
void testGetUserProfile()
void testInviteMember()
```

### Test Isolation

- Each test creates its own data
- Use @DirtiesContext where needed
- Clean up after tests
- Use Testcontainers for database isolation

### Test Coverage

- Cover happy paths
- Cover error cases
- Cover edge cases
- Test security constraints