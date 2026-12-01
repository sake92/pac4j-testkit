package org.pac4j.testkit;

/** Mandated paths, test credentials, and role constants shared by all scenarios and configs. */
public final class TestConstants {

    public static final String PROTECTED_PATH = "/protected";
    public static final String PROTECTED_ADMIN_PATH = "/protected/admin";
    public static final String LOGIN_PATH = "/login";
    public static final String CALLBACK_PATH = "/callback";
    public static final String LOGOUT_PATH = "/logout";
    public static final String UNPROTECTED_PATH = "/other";
    public static final String LOGOUT_CALLBACK_PATH = "/logout/callback";
    public static final String POST_LOGOUT_REDIRECT_PATH = "/";

    /** Query string used to check that requested URLs survive login unchanged (repeated key, encoded space). */
    public static final String QUERY_STRING = "tab=keys&tag=a&tag=b%20c";

    /** Public host the X-Forwarded-Host header claims in the reverse proxy scenario. */
    public static final String PROXY_HOST = "app.example.test";

    public static final String USERNAME = "testuser";
    public static final String PASSWORD = "testpass";
    public static final String ADMIN_USERNAME = "admin";
    public static final String ADMIN_PASSWORD = "adminpass";
    public static final String API_KEY = "test-api-key";
    /** Profile id the API key authenticator assigns (an API key identifies a client, not a user). */
    public static final String API_KEY_PROFILE_ID = "api-key-client";
    public static final String OIDC_CLIENT_ID = "test-client-id";
    public static final String OIDC_CLIENT_SECRET = "test-client-secret";

    public static final String ROLE_USER = "ROLE_USER";
    public static final String ROLE_ADMIN = "ROLE_ADMIN";

    private TestConstants() {}
}
