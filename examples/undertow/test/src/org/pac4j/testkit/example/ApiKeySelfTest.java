package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.ApiKeyScenarios;
import org.pac4j.testkit.TestConfigs;

class ApiKeySelfTest {
    private static ApiKeyTestServer server;
    private static String serverUrl;

    @BeforeAll
    static void startServer() {
        server = new ApiKeyTestServer(TestConfigs.directConfig());
        serverUrl = server.baseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @Test void happyPath() throws Exception { ApiKeyScenarios.runHappyPath(serverUrl); }
    @Test void badKey() throws Exception { ApiKeyScenarios.runBadKey(serverUrl); }
    @Test void missingKey() throws Exception { ApiKeyScenarios.runMissingKey(serverUrl); }
}
