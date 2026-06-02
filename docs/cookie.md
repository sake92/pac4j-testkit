# Cookie Session Test Scenarios

## Required Endpoints
- `GET /login` — login form
- `POST /login` — form submit, sets session cookie
- `GET /protected` — requires valid session
- `POST /logout` — invalidates session

## Scenarios

### runHappyPath(serverUrl)
1. `POST /login` with valid credentials -> 302 (session cookie set)
2. `GET /protected` with session cookie -> 200

### runLogout(serverUrl)
1. `POST /login` -> 302 (logged in)
2. `GET /protected` -> 200
3. `POST /logout` -> redirect
4. `GET /protected` -> 302 redirect to login

## Config
Use `TestConfigs.cookieConfig()`.
