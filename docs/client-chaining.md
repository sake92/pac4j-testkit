# Client Chaining Test Scenarios

Tests JWT + API Key client chaining, checking that the framework activates every client in the chain.

## Required Endpoints
- `GET /protected` — requires valid JWT OR valid API key

## Scenarios

### runJwtSucceeds(serverUrl)
1. `GET /protected` with `Authorization: Bearer <valid user token>`
2. Assert: 200, body `testuser`

### runApiKeySucceeds(serverUrl)
1. `GET /protected` with `X-Api-Key: test-api-key`
2. Assert: 200, body `api-key-client`

### runNeitherFails(serverUrl)
1. `GET /protected` with no auth headers
2. Assert: 401

## Config
Use `TestConfigs.chainedConfig()`. Chains JWT client first, then API key client as fallback. Tokens from `TestTokens`.
