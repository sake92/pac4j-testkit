# Session Management Test Scenarios

Uses Form-based authentication to test session behavior: isolation, fixation, cookie flags and concurrent sessions. Logout is covered in [form.md](form.md).

## Required Endpoints
- `GET /login` — HTML login form
- `POST /login` — form submit (username+password)
- `GET /protected` — requires authenticated session; body = profile id
- `POST /logout` — session invalidation

## Scenarios

### runSessionIsolation(serverUrl)
1. Client A: login as `testuser` → access `/protected` (200, `testuser`)
2. Client B: login as `admin` → access `/protected/admin` (200, `admin`)
3. Client A: `POST /logout`
4. Client A: `GET /protected` → 302 (logged out)
5. Client B: `GET /protected/admin` → 200, `admin` (still authenticated — isolated session)

### runSessionFixation(serverUrl)
1. `GET /protected` with no session → 302, and a pre-login session cookie must be issued (otherwise the check would pass trivially)
2. An attacker copies the client's cookies
3. The client logs in → `GET /protected` → 200, `testuser`
4. The attacker's copy: `GET /protected` → must not be 200 (the session must be renewed on login)

### runSessionCookieFlags(serverUrl)
1. `POST /login` with valid credentials
2. Assert: the response sets a cookie (the renewed session), and every cookie it sets is `HttpOnly` and has `SameSite`. `Secure` is not checked because the scenarios run over plain http.

### runConcurrentSessionsSeeOwnProfile(serverUrl)
1. Client A logs in as `testuser`, client B as `admin`; client C stays anonymous
2. 300 simultaneous `GET /protected` requests spread across the three clients
3. Assert: A always sees `testuser`, B always `admin`, C always gets 302. Catches session or profile state leaking between concurrent requests.

## Config
Use `TestConfigs.formConfig()`.
