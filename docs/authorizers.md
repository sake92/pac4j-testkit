# Authorizer & Matcher Test Scenarios

Three sub-categories: RequireAllRoles authorizer, HTTP Method Matcher, and Path Matcher. All use JWT-based authentication.

## RequireAllRoles

**Required Endpoints:** `GET /protected`  
**Config:** `TestConfigs.allRolesAuthorizerConfig()`

### runRequireAllRolesAccessGranted(serverUrl)
1. `GET /protected` with dual-role JWT (ROLE_USER + ROLE_ADMIN)
2. Assert: 200

### runRequireAllRolesAccessDenied(serverUrl)
1. `GET /protected` with user-only JWT (ROLE_USER only)
2. Assert: 403

---

## Method Matcher

**Required Endpoints:** `GET /protected`, `POST /protected`  
**Config:** `TestConfigs.methodMatcherConfig()` — allows GET, denies POST

### runMethodMatcherGetAllowed(serverUrl)
1. `GET /protected` with valid JWT
2. Assert: 200

### runMethodMatcherPostDenied(serverUrl)
1. `POST /protected` with valid JWT
2. Assert: 403 (POST denied by HttpMethodMatcher)

---

## Path Matcher

**Required Endpoints:** `GET /protected`, `GET /other`  
**Config:** `TestConfigs.pathMatcherConfig()` — excludes `/other` from security

### runPathMatcherProtected(serverUrl)
1. `GET /protected` with valid JWT
2. Assert: 200

### runPathMatcherOtherPublic(serverUrl)
1. `GET /other` with no auth
2. Assert: 200 (path excluded from security)

---

## Tokens
All scenarios use `TestTokens` JWT tokens:
- `validUserToken()` — ROLE_USER
- `validDualRoleToken()` — ROLE_USER + ROLE_ADMIN
- `validAdminToken()` — ROLE_ADMIN

Use `TestConstants.UNPROTECTED_PATH` (`/other`) when wiring the path matcher endpoint.
