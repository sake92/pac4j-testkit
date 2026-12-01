# Authorizer & Matcher Test Scenarios

Two sub-categories: HTTP Method Matcher and Path Matcher. Both check that the framework passes matcher names to pac4j and reports the request method and path correctly (pac4j `WebContext`). All use JWT-based authentication.

## Method Matcher

**Required Endpoints:** `GET /protected`, `POST /protected`  
**Config:** `TestConfigs.methodMatcherConfig()` — secure `/protected` with the `getOnly` matcher (matches GET only)

In pac4j a matcher decides which requests the security check runs on. A request that does not match skips the check entirely; it is not denied.

### runMethodMatcherGetAllowed(serverUrl)
1. `GET /protected` with valid JWT
2. Assert: 200, body `testuser`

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
2. Assert: 200, body `testuser`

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
- `validAdminToken()` — ROLE_ADMIN

Use `TestConstants.UNPROTECTED_PATH` (`/other`) when wiring the path matcher endpoint.
