# Authorizer & Matcher Test Scenarios

Three sub-categories: RequireAllRoles authorizer, HTTP Method Matcher, and Path Matcher. All use JWT-based authentication.

## RequireAllRoles

**Required Endpoints:** `GET /protected`  
**Config:** `TestConfigs.allRolesAuthorizerConfig()` — secure `/protected` with the `userAndAdmin` authorizer

### runRequireAllRolesAccessGranted(serverUrl)
1. `GET /protected` with dual-role JWT (ROLE_USER + ROLE_ADMIN)
2. Assert: 200

### runRequireAllRolesAccessDenied(serverUrl)
1. `GET /protected` with user-only JWT (ROLE_USER only)
2. Assert: 403

---

## Method Matcher

**Required Endpoints:** `GET /protected`, `POST /protected`  
**Config:** `TestConfigs.methodMatcherConfig()` — secure `/protected` with the `getOnly` matcher (matches GET only)

In pac4j a matcher decides which requests the security check runs on. A request that does not match skips the check entirely; it is not denied.

### runMethodMatcherGetAllowed(serverUrl)
1. `GET /protected` with valid JWT
2. Assert: 200

### runMethodMatcherGetRequiresAuth(serverUrl)
1. `GET /protected` with no token
2. Assert: 401

### runMethodMatcherPostSkipsSecurity(serverUrl)
1. `POST /protected` with no token
2. Assert: 200 (POST does not match, so security is skipped)

---

## Path Matcher

**Required Endpoints:** `GET /protected`, `GET /other`  
**Config:** `TestConfigs.pathMatcherConfig()` — apply the `excludedPath` matcher to a security check covering both paths; it excludes `/other`

### runPathMatcherProtected(serverUrl)
1. `GET /protected` with valid JWT
2. Assert: 200

### runPathMatcherProtectedRequiresAuth(serverUrl)
1. `GET /protected` with no token
2. Assert: 401 (without this, a server with no security at all would pass)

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
