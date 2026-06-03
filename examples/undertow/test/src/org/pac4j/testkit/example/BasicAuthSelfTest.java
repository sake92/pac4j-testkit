package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.BasicAuthScenarios;
import org.pac4j.testkit.TestConfigs;

class BasicAuthSelfTest {
    private static BasicAuthTestServer server;
    private static String serverUrl;

    @BeforeAll
    static void startServer() {
        server = new BasicAuthTestServer(TestConfigs.basicAuthConfig());
        serverUrl = server.baseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @Test void happyPath() throws Exception { BasicAuthScenarios.runHappyPath(serverUrl); }
    @Test void badCredentials() throws Exception { BasicAuthScenarios.runBadCredentials(serverUrl); }
    @Test void missingAuth() throws Exception { BasicAuthScenarios.runMissingAuth(serverUrl); }
}
