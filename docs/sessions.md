# Session Management Test Scenarios

Uses Form-based authentication to test session behavior: invalidation, isolation, fixation and cookie flags.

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

### runSessionFixation(serverUrl)
1. `GET /protected` with no session → 302 (a pre-login session cookie is issued)
2. An attacker copies the client's cookies
3. The client logs in → `GET /protected` → 200
4. The attacker's copy: `GET /protected` → must not be 200 (the session must be renewed on login)

### runSessionCookieFlags(serverUrl)
1. `POST /login` with valid credentials
2. Assert: the response sets a cookie (the renewed session), and every cookie it sets is `HttpOnly` and has `SameSite`. `Secure` is not checked because the scenarios run over plain http.

## Config
Use `TestConfigs.formConfig()`.
