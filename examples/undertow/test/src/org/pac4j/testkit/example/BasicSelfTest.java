package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.BasicScenarios;
import org.pac4j.testkit.TestConfigs;

class BasicSelfTest {
    private static BasicAuthTestServer server;
    private static String serverUrl;

    @BeforeAll
    static void startServer() {
        server = new BasicAuthTestServer(TestConfigs.basicConfig());
        serverUrl = server.baseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @Test void happyPath() throws Exception { BasicScenarios.runHappyPath(serverUrl); }
    @Test void badCredentials() throws Exception { BasicScenarios.runBadCredentials(serverUrl); }
    @Test void missingAuth() throws Exception { BasicScenarios.runMissingAuth(serverUrl); }
}
