# Form-Based Authentication Test Scenarios

## Required Endpoints
- `GET /login` — HTML form with method=post action=/login, username+password fields
- `POST /login` — form submit; success redirects to /protected; failure redirects to /login?error
- `GET /protected` — requires authenticated session

## Scenarios

### runHappyPath(serverUrl)
1. `POST /login` with `username=testuser&password=testpass`
2. Assert: 302 redirect to /protected
3. `GET /protected`
4. Assert: 200

### runBadCredentials(serverUrl)
1. `POST /login` with `username=testuser&password=wrongpassword`
2. Assert: 302 redirect containing /login and error

### runRedirectWhenUnauthenticated(serverUrl)
1. `GET /protected` with no session
2. Assert: 302 redirect to /login

## Config
Use `TestConfigs.formConfig()`. Test users: `testuser`/`testpass` (ROLE_USER) and `admin`/`adminpass` (ROLE_ADMIN).
