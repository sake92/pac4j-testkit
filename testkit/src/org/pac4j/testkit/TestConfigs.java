package org.pac4j.testkit;

import org.pac4j.core.authorization.authorizer.RequireAllRolesAuthorizer;
import org.pac4j.core.authorization.authorizer.RequireAnyRoleAuthorizer;
import org.pac4j.core.client.Clients;
import org.pac4j.core.config.Config;
import org.pac4j.core.context.HttpConstants;
import org.pac4j.core.http.url.DefaultUrlResolver;
import org.pac4j.core.matching.matcher.HttpMethodMatcher;
import org.pac4j.core.matching.matcher.PathMatcher;
import org.pac4j.http.client.direct.HeaderClient;
import org.pac4j.http.client.indirect.FormClient;
import org.pac4j.http.client.direct.DirectBasicAuthClient;
import org.pac4j.jwt.config.signature.RSASignatureConfiguration;
import org.pac4j.jwt.credentials.authenticator.JwtAuthenticator;
import org.pac4j.oidc.client.OidcClient;
import org.pac4j.oidc.config.OidcConfiguration;
import java.security.interfaces.RSAPublicKey;

/** Provides standard pac4j Config objects for each authentication mechanism. */
public final class TestConfigs {

    private TestConfigs() {}

    // --- shared helpers ---

    private static HeaderClient createJwtClient() {
        var signatureConfig = new RSASignatureConfiguration();
        signatureConfig.setPublicKey((RSAPublicKey) TestTokens.keyPair().getPublic());
        var client = new HeaderClient("Authorization", "Bearer ", new JwtAuthenticator(signatureConfig));
        client.setName("HeaderClient");
        return client;
    }

    // --- public config factories ---

    /** JWT via Authorization: Bearer token header. */
    public static Config jwtConfig() {
        var clients = new Clients(TestConstants.CALLBACK_PATH, createJwtClient());
        var config = new Config(clients);
        config.addAuthorizer("admin", new RequireAnyRoleAuthorizer(TestConstants.ROLE_ADMIN));
        return config;
    }

    /** Form-based authentication with username/password POST. */
    public static Config formConfig() {
        var formClient = new FormClient(TestConstants.LOGIN_PATH, TestAuthenticators.usernamePassword());
        formClient.setName("FormClient");
        var clients = new Clients(TestConstants.CALLBACK_PATH, formClient);
        var config = new Config(clients);
        config.addAuthorizer("admin", new RequireAnyRoleAuthorizer(TestConstants.ROLE_ADMIN));
        return config;
    }

    /** HTTP Basic authentication (direct client: 401 on missing/bad credentials). */
    public static Config basicAuthConfig() {
        var client = new DirectBasicAuthClient(TestAuthenticators.usernamePassword());
        client.setName("DirectBasicAuthClient");
        var clients = new Clients(TestConstants.CALLBACK_PATH, client);
        var config = new Config(clients);
        config.addAuthorizer("admin", new RequireAnyRoleAuthorizer(TestConstants.ROLE_ADMIN));
        return config;
    }

    /** JWT (Bearer token) AND API Key (X-Api-Key) chained on the same endpoint. JWT tried first. */
    public static Config chainedConfig() {
        var apiKeyClient = new HeaderClient("X-Api-Key", TestAuthenticators.apiKey());
        apiKeyClient.setName("ApiKeyClient");
        var clients = new Clients(TestConstants.CALLBACK_PATH, createJwtClient(), apiKeyClient);
        // with several clients and none named on the route, pac4j picks none: make both the default
        clients.setDefaultSecurityClients("HeaderClient,ApiKeyClient");
        var config = new Config(clients);
        config.addAuthorizer("admin", new RequireAnyRoleAuthorizer(TestConstants.ROLE_ADMIN));
        return config;
    }

    /** API key via X-Api-Key header. */
    public static Config directConfig() {
        var client = new HeaderClient("X-Api-Key", TestAuthenticators.apiKey());
        client.setName("ApiKeyClient");
        var clients = new Clients(TestConstants.CALLBACK_PATH, client);
        return new Config(clients);
    }

    /** JWT config where /protected requires BOTH ROLE_USER and ROLE_ADMIN. */
    public static Config allRolesAuthorizerConfig() {
        var clients = new Clients(TestConstants.CALLBACK_PATH, createJwtClient());
        var config = new Config(clients);
        config.addAuthorizer("admin", new RequireAnyRoleAuthorizer(TestConstants.ROLE_ADMIN));
        config.addAuthorizer("userAndAdmin", new RequireAllRolesAuthorizer(TestConstants.ROLE_USER, TestConstants.ROLE_ADMIN));
        return config;
    }

    /**
     * JWT config with a matcher named {@code "getOnly"} that only matches GET.
     * In pac4j, matchers select which requests the security check runs on, so a POST skips it.
     */
    public static Config methodMatcherConfig() {
        var clients = new Clients(TestConstants.CALLBACK_PATH, createJwtClient());
        var config = new Config(clients);
        config.addMatcher("getOnly", new HttpMethodMatcher(HttpConstants.HTTP_METHOD.GET));
        return config;
    }

    /** JWT config where /protected requires auth but /other is public via PathMatcher. */
    public static Config pathMatcherConfig() {
        var clients = new Clients(TestConstants.CALLBACK_PATH, createJwtClient());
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
        oidcConfig.setClientId(TestConstants.OIDC_CLIENT_ID);
        oidcConfig.setSecret(TestConstants.OIDC_CLIENT_SECRET);
        oidcConfig.setDiscoveryURI(mockOAuthServerUrl + "/default/.well-known/openid-configuration");
        var oidcClient = new OidcClient(oidcConfig);
        oidcClient.setName("OidcClient");
        var clients = new Clients(TestConstants.CALLBACK_PATH, oidcClient);
        // the IdP redirects the browser to redirect_uri, so it must be absolute (pac4j completes it from the request)
        clients.setUrlResolver(new DefaultUrlResolver(true));
        return new Config(clients);
    }
}
