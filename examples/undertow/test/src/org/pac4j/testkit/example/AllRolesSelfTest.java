package org.pac4j.testkit.example;

import org.junit.jupiter.api.*;
import org.pac4j.testkit.AuthorizerScenarios;
import org.pac4j.testkit.TestConfigs;

class AllRolesSelfTest {
    private static JwtTestServer server;
    private static String serverUrl;

    @BeforeAll
    static void startServer() {
        server = new JwtTestServer(TestConfigs.allRolesAuthorizerConfig(), "userAndAdmin");
        serverUrl = server.baseUrl();
    }

    @AfterAll
    static void stopServer() {
        server.close();
    }

    @Test void accessGranted() throws Exception {
        AuthorizerScenarios.runRequireAllRolesAccessGranted(serverUrl);
    }

    @Test void accessDenied() throws Exception {
        AuthorizerScenarios.runRequireAllRolesAccessDenied(serverUrl);
    }
}
