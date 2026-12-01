# pac4j-testkit

Framework-agnostic testkit for [pac4j](https://github.com/pac4j/pac4j) security library integrations.

Zero test-framework dependency — failed checks throw `AssertionError`.

## Quick Start

Add the dependency to your build:

```
# Maven
<dependency>
    <groupId>ba.sake</groupId>
    <artifactId>pac4j-testkit</artifactId>
    <version>0.2.0</version>
    <scope>test</scope>
</dependency>
```

Snapshots of `main` are published to `https://central.sonatype.com/repository/maven-snapshots`.

### 1. Implement the mandated endpoints

Expose the endpoints relevant to the auth mechanisms you are testing:

| Path | Method | Purpose | Required For |
|------|--------|---------|--------------|
| `/protected` | GET | Any valid auth -> 200 | All mechanisms |
| `/protected/admin` | GET | Admin role -> 200, user -> 403 | JWT, Form |
| `/other` | GET | Excluded by the path matcher -> 200 without auth | Matchers |
| `/login` | GET | Form login page (HTML) | Form |
| `/login` | POST | Form submit (username+password) | Form |
| `/callback` | GET | OIDC callback | Oidc |
| `/logout` | POST | Session invalidation | Form, Oidc |

For the OIDC proxy scenario the server must trust `X-Forwarded-*` headers (see [docs/oidc.md](docs/oidc.md)).

`/protected` and `/protected/admin` must respond with **the authenticated profile's id as the whole body** (e.g. `testuser`), read the way application code in your framework reads it. The scenarios check it, so they cover how the profile reaches the application, including when many requests arrive at once.

### 2. Wire up your test

```java
import org.pac4j.testkit.*;

class MyFrameworkJwtIntegrationTest {

    static String serverUrl;

    @BeforeAll static void startServer() {
        // Start your embedded server with TestConfigs.jwtConfig()
        serverUrl = MyFramework.startEmbeddedServer(TestConfigs.jwtConfig());
    }

    @AfterAll static void stopServer() {
        MyFramework.stopEmbeddedServer();
    }

    @Test void jwtHappyPath()    throws Exception { JwtScenarios.runHappyPath(serverUrl); }
    @Test void jwtMissingToken() throws Exception { JwtScenarios.runMissingToken(serverUrl); }
    @Test void jwtAdminAccess()  throws Exception { JwtScenarios.runAdminAccess(serverUrl); }
    @Test void jwtAdminDenied()  throws Exception { JwtScenarios.runAdminDenied(serverUrl); }
}
```

## Scope

The scenarios check how a framework integrates pac4j and what a client can observe over HTTP: status codes, redirects, headers, cookies and sessions. They do not re-test pac4j's own logic (token signature checks, OIDC token validation, state/nonce handling): pac4j decides those no matter which framework hosts it.

## Auth Mechanisms

| Mechanism | Scenarios | Documentation |
|-----------|-----------|---------------|
| JWT (Bearer token) | 5 | [docs/jwt.md](docs/jwt.md) |
| Form login | 7 | [docs/form.md](docs/form.md) |
| OIDC (authorization code) | 6 | [docs/oidc.md](docs/oidc.md) |
| HTTP Basic Auth | 3 | [docs/basic-auth.md](docs/basic-auth.md) |
| API Key | 2 | [docs/apikey.md](docs/apikey.md) |
| Client chaining (JWT + API Key) | 3 | [docs/client-chaining.md](docs/client-chaining.md) |
| Matchers (method, path) | 6 | [docs/authorizers.md](docs/authorizers.md) |
| Session management | 4 | [docs/sessions.md](docs/sessions.md) |

## Additional Notes

**OIDC testing** uses `MockOAuth2Server` (`no.nav.security:mock-oauth2-server`), which comes with the testkit as a transitive dependency.

**TestTokens** provides pre-built JWT tokens for all admin/user/expired/garbage scenarios.  
**TestConstants** defines all endpoint paths, credentials, and role constants — use these to wire your mandated endpoints.  
**TestAuthenticators** provides pac4j authenticators that accept exactly the test credentials, for when you build your own `Config`.

## Reference Implementation

See `examples/undertow/` for a complete example using [undertow-pac4j](https://github.com/pac4j/undertow-pac4j).

## License

Apache 2.0
