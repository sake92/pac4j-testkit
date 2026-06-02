# pac4j-testkit

Framework-agnostic testkit for [pac4j](https://github.com/pac4j/pac4j) security library integrations.

Zero test-framework dependency — uses plain Java `assert`.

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
| `/protected/admin` | GET | Admin role -> 200, user -> 403 | JWT, Basic, Form, Cookie |
| `/login` | GET | Form login page (HTML) | Form, Cookie |
| `/login` | POST | Form submit (username+password) | Form, Cookie |
| `/callback` | GET | OAuth callback | OAuth |
| `/logout` | POST | Session invalidation | Cookie |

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

## Auth Mechanisms

| Mechanism | Scenarios | Documentation |
|-----------|-----------|---------------|
| JWT (Bearer token) | 6 | [docs/jwt.md](docs/jwt.md) |
| Form login | 3 | [docs/form.md](docs/form.md) |
| OAuth2/OIDC | 2 | [docs/oauth.md](docs/oauth.md) |
| HTTP Basic | 3 | [docs/basic.md](docs/basic.md) |
| API Key | 3 | [docs/apikey.md](docs/apikey.md) |
| Cookie session | 2 | [docs/cookie.md](docs/cookie.md) |

## Reference Implementation

See `examples/undertow/` for a complete example using [undertow-pac4j](https://github.com/pac4j/undertow-pac4j).

## License

Apache 2.0
