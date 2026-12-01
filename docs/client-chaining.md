# Client Chaining Test Scenarios

Tests JWT + API Key client chaining, where the first matching client wins and subsequent clients serve as fallbacks.

## Required Endpoints
- `GET /protected` — requires valid JWT OR valid API key

## Scenarios

### runJwtSucceeds(serverUrl)
1. `GET /protected` with `Authorization: Bearer <valid user token>`
2. Assert: 200

### runApiKeySucceeds(serverUrl)
1. `GET /protected` with `X-Api-Key: test-api-key`
2. Assert: 200

### runNeitherFails(serverUrl)
1. `GET /protected` with no auth headers
2. Assert: 401

### runJwtValidApiKeyInvalid(serverUrl)
1. `GET /protected` with valid JWT + invalid API key
2. Assert: 200 (first client — JWT — matches)

### runJwtExpiredApiKeyValid(serverUrl)
1. `GET /protected` with expired JWT + valid API key
2. Assert: 200 (JWT fails, falls through to API key client). This is pac4j's default: an invalid credential from one client does not stop the next one.

## Config
Use `TestConfigs.chainedConfig()`. Chains JWT client first, then API key client as fallback. Tokens from `TestTokens`.
