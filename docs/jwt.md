# JWT (Bearer Token) Test Scenarios

## Required Endpoints
- `GET /protected` — any valid JWT -> 200
- `GET /protected/admin` — admin JWT -> 200, user JWT -> 403

## Scenarios

### runHappyPath(serverUrl)
1. `GET /protected` with `Authorization: Bearer <valid user token>`
2. Assert: 200

### runMissingToken(serverUrl)
1. `GET /protected` with no Authorization header
2. Assert: 401

### runInvalidToken(serverUrl)
1. `GET /protected` with `Authorization: Bearer <garbage>`
2. Assert: 401

### runExpiredToken(serverUrl)
1. `GET /protected` with `Authorization: Bearer <expired token>`
2. Assert: 401

### runAdminAccess(serverUrl)
1. `GET /protected/admin` with `Authorization: Bearer <admin token>`
2. Assert: 200

### runAdminDenied(serverUrl)
1. `GET /protected/admin` with `Authorization: Bearer <user token>`
2. Assert: 403

## Config
Use `TestConfigs.jwtConfig()`. Provides a `HeaderClient` configured with
`Authorization: Bearer <token>` extraction and RSA256 JWT verification.
The RSA public key matches the private key used by `TestTokens`.
