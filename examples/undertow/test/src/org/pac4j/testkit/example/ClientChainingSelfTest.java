package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.ClientChainingScenarios;
import org.pac4j.testkit.TestConfigs;

class ClientChainingSelfTest {
    private static ChainedTestServer server;
    private static String serverUrl;

    @BeforeAll
    static void startServer() {
        server = new ChainedTestServer(TestConfigs.chainedConfig());
        serverUrl = server.baseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @Test void jwtSucceeds()     throws Exception { ClientChainingScenarios.runJwtSucceeds(serverUrl); }
    @Test void apiKeySucceeds()  throws Exception { ClientChainingScenarios.runApiKeySucceeds(serverUrl); }
    @Test void neitherFails()    throws Exception { ClientChainingScenarios.runNeitherFails(serverUrl); }
    @Test void jwtPriority()     throws Exception { ClientChainingScenarios.runJwtPriorityOverApiKey(serverUrl); }
    @Test void jwtValidApiKeyInvalid() throws Exception { ClientChainingScenarios.runJwtValidApiKeyInvalid(serverUrl); }
    @Test void jwtExpiredApiKeyValid()  throws Exception { ClientChainingScenarios.runJwtExpiredApiKeyValid(serverUrl); }
}
