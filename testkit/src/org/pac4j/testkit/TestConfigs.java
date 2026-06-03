package org.pac4j.testkit;

import org.pac4j.core.authorization.authorizer.RequireAllRolesAuthorizer;
import org.pac4j.core.authorization.authorizer.RequireAnyRoleAuthorizer;
import org.pac4j.core.client.Clients;
import org.pac4j.core.matching.matcher.HttpMethodMatcher;
import org.pac4j.core.matching.matcher.PathMatcher;
import org.pac4j.core.config.Config;
import org.pac4j.http.client.direct.HeaderClient;
import org.pac4j.http.client.indirect.FormClient;
import org.pac4j.http.credentials.authenticator.test.SimpleTestUsernamePasswordAuthenticator;
import org.pac4j.http.credentials.authenticator.test.SimpleTestTokenAuthenticator;
import org.pac4j.jwt.config.signature.RSASignatureConfiguration;
import org.pac4j.jwt.credentials.authenticator.JwtAuthenticator;
import org.pac4j.oidc.client.OidcClient;
import org.pac4j.oidc.config.OidcConfiguration;
import java.security.interfaces.RSAPublicKey;

/** Provides standard pac4j Config objects for each authentication mechanism. */
public final class TestConfigs {

    private TestConfigs() {}

    /** JWT via Authorization: Bearer token header. */
    public static Config jwtConfig() {
        var signatureConfig = new RSASignatureConfiguration();
        signatureConfig.setPublicKey((RSAPublicKey) TestTokens.keyPair().getPublic());
        var authenticator = new JwtAuthenticator(signatureConfig);
        var client = new HeaderClient("Authorization", "Bearer ", authenticator);
        client.setName("HeaderClient");
        var clients = new Clients(TestConstants.CALLBACK_PATH, client);
        var config = new Config(clients);
        config.addAuthorizer("admin", new RequireAnyRoleAuthorizer(TestConstants.ROLE_ADMIN));
        return config;
    }

    /** Form-based authentication with username/password POST. */
    public static Config formConfig() {
        var authenticator = new SimpleTestUsernamePasswordAuthenticator();
        var formClient = new FormClient(TestConstants.LOGIN_PATH, authenticator);
        formClient.setName("FormClient");
        var clients = new Clients(TestConstants.CALLBACK_PATH, formClient);
        var config = new Config(clients);
        config.addAuthorizer("admin", new RequireAnyRoleAuthorizer(TestConstants.ROLE_ADMIN));
        return config;
    }

    /** HTTP Basic authentication. */
    public static Config basicAuthConfig() {
        var authenticator = new SimpleTestUsernamePasswordAuthenticator();
        var client = new org.pac4j.http.client.indirect.IndirectBasicAuthClient(authenticator);
        client.setName("IndirectBasicAuthClient");
        var clients = new Clients(TestConstants.CALLBACK_PATH, client);
        var config = new Config(clients);
        config.addAuthorizer("admin", new RequireAnyRoleAuthorizer(TestConstants.ROLE_ADMIN));
        return config;
    }

    /** JWT (Bearer token) AND API Key (X-Api-Key) chained on the same endpoint. JWT tried first. */
    public static Config chainedConfig() {
        var signatureConfig = new RSASignatureConfiguration();
        signatureConfig.setPublicKey((RSAPublicKey) TestTokens.keyPair().getPublic());
        var jwtClient = new HeaderClient("Authorization", "Bearer ", new JwtAuthenticator(signatureConfig));
        jwtClient.setName("JwtClient");
        var apiKeyClient = new HeaderClient("X-Api-Key", new SimpleTestTokenAuthenticator());
        apiKeyClient.setName("ApiKeyClient");
        var clients = new Clients(TestConstants.CALLBACK_PATH, jwtClient, apiKeyClient);
        var config = new Config(clients);
        config.addAuthorizer("admin", new RequireAnyRoleAuthorizer(TestConstants.ROLE_ADMIN));
        return config;
    }

    /** API key via X-Api-Key header. */
    public static Config directConfig() {
        var authenticator = new SimpleTestTokenAuthenticator();
        var client = new HeaderClient("X-Api-Key", authenticator);
        client.setName("ApiKeyClient");
        var clients = new Clients(TestConstants.CALLBACK_PATH, client);
        return new Config(clients);
    }

    /**
     * OAuth2/OIDC authorization code flow with support for RP-initiated logout.
     * The framework integrator must wire a LogoutHandler at /logout when using this config.
     * @param mockOAuthServerUrl base URL of the running mock-oauth2-server
     */
    public static Config oidcLogoutConfig(String mockOAuthServerUrl) {
        return oidcConfig(mockOAuthServerUrl);
    }

    /** JWT config where /protected requires BOTH ROLE_USER and ROLE_ADMIN. */
    public static Config allRolesAuthorizerConfig() {
        var signatureConfig = new RSASignatureConfiguration();
        signatureConfig.setPublicKey((RSAPublicKey) TestTokens.keyPair().getPublic());
        var client = new HeaderClient("Authorization", "Bearer ", new JwtAuthenticator(signatureConfig));
        client.setName("HeaderClient");
        var clients = new Clients(TestConstants.CALLBACK_PATH, client);
        var config = new Config(clients);
        config.addAuthorizer("admin", new RequireAllRolesAuthorizer(TestConstants.ROLE_ADMIN));
        config.addAuthorizer("userAndAdmin", new RequireAllRolesAuthorizer(TestConstants.ROLE_USER, TestConstants.ROLE_ADMIN));
        return config;
    }

    /** JWT config where /protected allows GET but denies POST via HttpMethodMatcher. */
    public static Config methodMatcherConfig() {
        var signatureConfig = new RSASignatureConfiguration();
        signatureConfig.setPublicKey((RSAPublicKey) TestTokens.keyPair().getPublic());
        var client = new HeaderClient("Authorization", "Bearer ", new JwtAuthenticator(signatureConfig));
        client.setName("HeaderClient");
        var clients = new Clients(TestConstants.CALLBACK_PATH, client);
        var config = new Config(clients);
        config.addMatcher("postDenied", new HttpMethodMatcher(org.pac4j.core.context.HttpConstants.HTTP_METHOD.GET));
        return config;
    }

    /** JWT config where /protected requires auth but /other is public via PathMatcher. */
    public static Config pathMatcherConfig() {
        var signatureConfig = new RSASignatureConfiguration();
        signatureConfig.setPublicKey((RSAPublicKey) TestTokens.keyPair().getPublic());
        var client = new HeaderClient("Authorization", "Bearer ", new JwtAuthenticator(signatureConfig));
        client.setName("HeaderClient");
        var clients = new Clients(TestConstants.CALLBACK_PATH, client);
        var config = new Config(clients);
        config.addMatcher("excludedPath", new PathMatcher().excludePath(TestConstants.UNPROTECTED_PATH));
        return config;
    }

    /**
     * OAuth2/OIDC authorization code flow via mock-oauth2-server.
     * @param mockOAuthServerUrl base URL of the running mock-oauth2-server (e.g. http://localhost:12345)
     */
    public static Config oidcConfig(String mockOAuthServerUrl) {
        var oidcConfig = new OidcConfiguration();
        oidcConfig.setClientId("test-client-id");
        oidcConfig.setSecret("test-client-secret");
        oidcConfig.setDiscoveryURI(mockOAuthServerUrl + "/default/.well-known/openid-configuration");
        var oidcClient = new OidcClient(oidcConfig);
        oidcClient.setName("OidcClient");
        var clients = new Clients(TestConstants.CALLBACK_PATH, oidcClient);
        return new Config(clients);
    }
}
