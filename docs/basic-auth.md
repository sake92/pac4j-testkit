# HTTP Basic Authentication Test Scenarios

## Required Endpoints
- `GET /protected` — requires valid Basic auth

## Scenarios

### runHappyPath(serverUrl)
1. `GET /protected` with `Authorization: Basic dGVzdHVzZXI6dGVzdHBhc3M=`
2. Assert: 200, body `testuser`

### runBadCredentials(serverUrl)
1. `GET /protected` with Basic header containing wrong password
2. Assert: 401, with a `WWW-Authenticate: Basic` challenge

### runMissingAuth(serverUrl)
1. `GET /protected` with no Authorization header
2. Assert: 401, with a `WWW-Authenticate: Basic` challenge

## Config
Use `TestConfigs.basicAuthConfig()` (a `DirectBasicAuthClient`). Test users: `testuser`/`testpass` (ROLE_USER) and `admin`/`adminpass` (ROLE_ADMIN).
