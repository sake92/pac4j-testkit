package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.AuthorizerScenarios;
import org.pac4j.testkit.TestConfigs;

class MethodMatcherSelfTest {
    private static MethodMatcherTestServer server;
    private static String serverUrl;

    @BeforeAll
    static void startServer() {
        server = new MethodMatcherTestServer(TestConfigs.methodMatcherConfig());
        serverUrl = server.baseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @Test void getAllowed() throws Exception {
        AuthorizerScenarios.runMethodMatcherGetAllowed(serverUrl);
    }

    @Test void getRequiresAuth() throws Exception {
        AuthorizerScenarios.runMethodMatcherGetRequiresAuth(serverUrl);
    }

    @Test void postSkipsSecurity() throws Exception {
        AuthorizerScenarios.runMethodMatcherPostSkipsSecurity(serverUrl);
    }
}
