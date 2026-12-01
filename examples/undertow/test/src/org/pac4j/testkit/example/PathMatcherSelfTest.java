package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.AuthorizerScenarios;
import org.pac4j.testkit.TestConfigs;

class PathMatcherSelfTest {
    private static PathMatcherTestServer server;
    private static String serverUrl;

    @BeforeAll
    static void startServer() {
        server = new PathMatcherTestServer(TestConfigs.pathMatcherConfig());
        serverUrl = server.baseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @Test void pathProtected() throws Exception {
        AuthorizerScenarios.runPathMatcherProtected(serverUrl);
    }

    @Test void protectedRequiresAuth() throws Exception {
        AuthorizerScenarios.runPathMatcherProtectedRequiresAuth(serverUrl);
    }

    @Test void otherPublic() throws Exception {
        AuthorizerScenarios.runPathMatcherOtherPublic(serverUrl);
    }
}
