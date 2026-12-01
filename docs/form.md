# Form-Based Authentication Test Scenarios

## Required Endpoints
- `GET /login` — HTML form with method=post action=/login, username+password fields
- `POST /login` — form submit; success redirects to originally requested URL; failure redirects to /login?error
- `GET /protected` — requires authenticated session
- `GET /protected/admin` — admin role required
- `POST /logout` — session invalidation; POST only (GET must not log out)

## Scenarios

### runHappyPath(serverUrl)
1. `POST /login` with `username=testuser&password=testpass`
2. Assert: 302 or 303 redirect to /protected
3. `GET /protected`
4. Assert: 200

### runLogoutRequiresPost(serverUrl)
1. Log in
2. `GET /logout`
3. `GET /protected` → 200 (still logged in: logout changes state, so it must be POST-only)

### runBadCredentials(serverUrl)
1. `POST /login` with `username=testuser&password=wrongpassword`
2. Assert: 302 or 303 redirect containing /login and error
3. `GET /protected` → 302 (the failed login left no authenticated session)

### runRedirectAfterLoginToRequestedUrl(serverUrl)
1. `GET /protected/admin` with no session
2. Assert: 302 redirect to /login
3. `POST /login` with `username=admin&password=adminpass`
4. Assert: 302 or 303 redirect to /protected/admin (preserves originally requested URL)
5. `GET /protected/admin`
6. Assert: 200, body `admin`

### runRedirectAfterLoginKeepsQueryString(serverUrl)
1. `GET /protected/admin?tab=keys&tag=a&tag=b%20c` with no session → 302 to /login
2. `POST /login` as admin
3. Assert: the redirect goes back to `/protected/admin?tab=keys&tag=a&tag=b%20c`, with the query string unchanged (not dropped, not re-encoded, repeated keys kept)
4. `GET` it → 200, body `admin`

### runRedirectWhenUnauthenticated(serverUrl)
1. `GET /protected` with no session
2. Assert: 302 redirect to /login

### runLogoutWithCustomRedirect(serverUrl)
1. `POST /login` with valid credentials → authenticated
2. `POST /logout`
3. Assert: redirect Location is "/"
4. `GET /protected` → 302 redirect to /login (session invalidated)

## Config
Use `TestConfigs.formConfig()`. Test users: `testuser`/`testpass` (ROLE_USER) and `admin`/`adminpass` (ROLE_ADMIN).
