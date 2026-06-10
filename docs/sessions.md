# Session Management Test Scenarios

Uses Form-based authentication to test session behavior: invalidation and isolation.

## Required Endpoints
- `GET /login` — HTML login form
- `POST /login` — form submit (username+password)
- `GET /protected` — requires authenticated session
- `POST /logout` — session invalidation

## Scenarios

### runSessionInvalidation(serverUrl)
1. `POST /login` with valid credentials → authenticated
2. `GET /protected` → 200 (session active)
3. `POST /logout`
4. `GET /protected` → 302 (session invalidated, redirect to /login)

### runSessionIsolation(serverUrl)
1. Client A: login as `testuser` → access `/protected` (200)
2. Client B: login as `admin` → access `/protected` (200)
3. Client A: `POST /logout`
4. Client A: `GET /protected` → 302 (logged out)
5. Client B: `GET /protected` → 200 (still authenticated — isolated session)

## Config
Use `TestConfigs.formConfig()`.
