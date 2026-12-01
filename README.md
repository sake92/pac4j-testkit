# pac4j-testkit

Framework-agnostic testkit for [pac4j](https://github.com/pac4j/pac4j) security library integrations.

Zero test-framework dependency — failed checks throw `AssertionError`, regardless of the JVM `-ea` flag.

## Quick Start

Add the dependency to your build:

```
# Maven
<dependency>
    <groupId>ba.sake</groupId>
    <artifactId>pac4j-testkit</artifactId>
    <version>0.1.0</version>
    <scope>test</scope>
</dependency>
```

### 1. Implement the mandated endpoints

Expose the endpoints relevant to the auth mechanisms you are testing:

| Path | Method | Purpose | Required For |
|------|--------|---------|--------------|
| `/protected` | GET | Any valid auth -> 200 | All mechanisms |
| `/protected/admin` | GET | Admin role -> 200, user -> 403 | JWT, Form |
| `/login` | GET | Form login page (HTML) | Form |
| `/login` | POST | Form submit (username+password) | Form |
| `/callback` | GET | OIDC callback | Oidc |
| `/logout` | POST | Session invalidation | Form, Oidc |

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
    @Test void jwtInvalidToken() throws Exception { JwtScenarios.runInvalidToken(serverUrl); }
    @Test void jwtExpiredToken() throws Exception { JwtScenarios.runExpiredToken(serverUrl); }
    @Test void jwtAdminAccess()  throws Exception { JwtScenarios.runAdminAccess(serverUrl); }
    @Test void jwtAdminDenied()  throws Exception { JwtScenarios.runAdminDenied(serverUrl); }
}
```

### 3. Run your tests

The testkit scenarios throw `AssertionError` on failure with descriptive messages.

## Scope

The scenarios check how a framework integrates pac4j and what a client can observe over HTTP: status codes, redirects, headers, cookies and sessions. They do not re-test pac4j's own logic (token signature checks, OIDC token validation, state/nonce handling): pac4j decides those no matter which framework hosts it.

## Auth Mechanisms

| Mechanism | Scenarios | Documentation |
|-----------|-----------|---------------|
| JWT (Bearer token) | 6 | [docs/jwt.md](docs/jwt.md) |
| Form login | 7 | [docs/form.md](docs/form.md) |
| OIDC (authorization code) | 5 | [docs/oidc.md](docs/oidc.md) |
| HTTP Basic Auth | 3 | [docs/basic-auth.md](docs/basic-auth.md) |
| API Key | 3 | [docs/apikey.md](docs/apikey.md) |
| Client chaining (JWT + API Key) | 5 | [docs/client-chaining.md](docs/client-chaining.md) |
| Authorizers (roles, method, path) | 8 | [docs/authorizers.md](docs/authorizers.md) |
| Session management | 4 | [docs/sessions.md](docs/sessions.md) |

## Additional Notes

**OIDC testing** requires the `MockOAuth2Server` dependency:

```
<dependency>
    <groupId>no.nav.security</groupId>
    <artifactId>mock-oauth2-server</artifactId>
    <version>4.0.0</version>
    <scope>test</scope>
</dependency>
```

**TestTokens** provides pre-built JWT tokens for all admin/user/expired/garbage scenarios.  
**TestConstants** defines all endpoint paths, credentials, and role constants — use these to wire your mandated endpoints.  
**TestAuthenticators** provides pac4j authenticators that accept exactly the test credentials, for when you build your own `Config`.

## Reference Implementation

See `examples/undertow/` for a complete example using [undertow-pac4j](https://github.com/pac4j/undertow-pac4j).

## License

Apache 2.0
