# AGENTS.md

## Build System: Deder

This project uses **[deder](https://github.com/sake92/deder)** (v0.14.1), a Pkl-based JVM build tool with a client-server architecture. There is **no `build.sbt`, `pom.xml`, or `build.gradle`**. All build config lives in `deder.pkl`.

**Prerequisites:** Java 21 (Temurin), deder CLI (`brew install sake92/tap/deder`).

### Key Commands

```sh
deder exec -t compile                    # compile all modules
deder exec -t test                       # run all tests (forked JVMs, CI mode)
deder exec -t testInMemory               # run tests in-process (faster, for dev)
deder exec -t test org.pac4j.testkit.example.JwtSelfTest           # single test class
deder exec -t test org.pac4j.testkit.example.JwtSelfTest#happyPath # single method
deder exec -t test -m undertow-example-test  # tests for a specific module
deder clean                              # clean all output
deder modules                            # list all modules
```

`test` forks each test class into its own JVM (isolated, parallel). Use `testInMemory` during development for faster feedback.

## Project Structure

Module layout is defined by `root` fields in `deder.pkl`, not by standard Maven/Gradle conventions:

| Directory | Module | Published? |
|---|---|---|
| `testkit/src/` | `pac4j-testkit` (library) | Yes → Maven Central (`ba.sake`) |
| `examples/undertow/src/` | `undertow-example` (server) | No |
| `examples/undertow/test/` | `undertow-example-test` (tests) | No |

There is no `module-info.java` — the project does not use JPMS.

## Library Architecture

The testkit is **framework-agnostic by inversion of control**:

1. **The testkit provides**: `Config` objects (via `TestConfigs`) and scenario methods (via `*Scenarios` classes). It never touches any web framework.
2. **The framework integrator provides**: an embedded server wired with the testkit's `Config`, implementing mandated endpoints. Then calls scenario methods against the server's base URL.

### Public API (`package org.pac4j.testkit`)

- `TestConfigs` — factory for pac4j `Config` objects (one per auth mechanism)
- `TestConstants` — endpoint paths, credentials, role constants
- `TestTokens` — JWT token factory (shares key with `TestConfigs.jwtConfig()`)
- `JwtScenarios`, `FormScenarios`, `BasicScenarios`, `ApiKeyScenarios`, `CookieScenarios`, `OAuthScenarios` — scenario runner classes (all have private constructors, static methods)

`TestHttpClient` and `HttpResponse` are **package-private** — internal implementation, not part of the exported API.

### Mandated Endpoints (contract between testkit and framework integrator)

| Path | Method | Required for |
|---|---|---|
| `/protected` | GET | All mechanisms |
| `/protected/admin` | GET | JWT, Basic, Form, Cookie |
| `/login` | GET, POST | Form, Cookie |
| `/callback` | GET | OAuth |
| `/logout` | POST | Cookie |

## Tests

The library itself has **no unit tests**. The example Undertow tests under `examples/undertow/test/` serve as the only automated verification — they exercise every scenario against a real pac4j integration (Undertow).

Test classes are **package-private** (`class JwtSelfTest` — no `public`). Each test class follows the same pattern: start server in `@BeforeAll`, call scenario methods in `@Test`, stop server in `@AfterAll`.

## Code Style

- 4-space indentation, LF line endings, UTF-8
- No trailing whitespace trim (`trim_trailing_whitespace = false`)
- No final newline required (`insert_final_newline = false`)
- Utility classes use private constructors (no instantiation)
- Minimal public surface — keep internal classes package-private
