# JWT (Bearer Token) Test Scenarios

## Required Endpoints
- `GET /protected` — any valid JWT -> 200, body = profile id
- `GET /protected/admin` — admin JWT -> 200 (body = profile id), user JWT -> 403

## Scenarios

### runHappyPath(serverUrl)
1. `GET /protected` with `Authorization: Bearer <valid user token>`
2. Assert: 200, body `testuser`

### runMissingToken(serverUrl)
1. `GET /protected` with no Authorization header
2. Assert: 401

### runAdminAccess(serverUrl)
1. `GET /protected/admin` with `Authorization: Bearer <admin token>`
2. Assert: 200, body `admin`

### runAdminDenied(serverUrl)
1. `GET /protected/admin` with `Authorization: Bearer <user token>`
2. Assert: 403

### runConcurrentRequestsSeeOwnProfile(serverUrl)
1. 300 simultaneous `GET /protected` requests, a third each with the user token, the admin token and no token
2. Assert: every request sees exactly its own profile (`testuser` / `admin`), and the ones without a token get 401. Catches profile or request-context state leaking between concurrent requests (thread-locals, shared mutable state, async context propagation).

## Config
Use `TestConfigs.jwtConfig()`. Provides a `HeaderClient` configured with
`Authorization: Bearer <token>` extraction and RSA256 JWT verification.
The RSA public key matches the private key used by `TestTokens`.
