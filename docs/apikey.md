# API Key Test Scenarios

## Required Endpoints
- `GET /protected` — requires valid X-Api-Key header

## Scenarios

### runHappyPath(serverUrl)
1. `GET /protected` with `X-Api-Key: test-api-key`
2. Assert: 200

### runBadKey(serverUrl)
1. `GET /protected` with `X-Api-Key: wrong-key`
2. Assert: 401

### runMissingKey(serverUrl)
1. `GET /protected` with no X-Api-Key header
2. Assert: 401

## Config
Use `TestConfigs.directConfig()`. Valid key: `test-api-key`.
